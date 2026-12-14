package com.supermanflight.client;

import com.supermanflight.FlightStatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Física y cámara del vuelo. Todo corre en el cliente:
 *  - START_CLIENT_TICK: leemos teclas y calculamos la velocidad deseada (antes de que Minecraft mueva al jugador).
 *  - END_CLIENT_TICK:   miramos choques y actualizamos FOV / inclinación / partículas.
 */
public final class FlightController {
	private FlightController() {}

	private static boolean flying;
	/** Nuestra velocidad "real" en bloques/tick (no dependemos de la fricción de Minecraft). */
	private static Vec3 vel = Vec3.ZERO;
	private static int flightTicks;
	private static float lastYaw;

	/** Vista de cámara que tenías antes de despegar (null = no la hemos tocado). */
	private static CameraType previousCamera;

	// Cámara
	private static float rollFiltered;
	private static float rollRender;
	private static int baseFov = -1;
	private static double fovExtra;

	// Supersónico
	private static final SoundEvent BOOM_SOUND = SoundEvent.createVariableRangeEvent(
		ResourceLocation.fromNamespaceAndPath("minecraft", "entity.warden.sonic_boom"));
	private static float shakeFiltered;
	private static float shakeBurst;
	private static float shakeRender;
	private static boolean sonicArmed = true;

	// Frenado en seco / aterrizaje heroico
	private static final SoundEvent IMPACT_SOUND = SoundEvent.createVariableRangeEvent(
		ResourceLocation.fromNamespaceAndPath("minecraft", "entity.generic.explode"));
	private static int brakeTicks;
	private static boolean slamming;
	private static int cameraRestoreDelay;

	// ------------------------------------------------------------------ API para el mixin de cámara

	/** Inclinación (en grados) a aplicar a la cámara este frame, suavizada por frame. */
	public static float nextRenderRoll() {
		rollRender += (rollFiltered - rollRender) * 0.15f;
		if (Math.abs(rollRender) < 0.01f && Math.abs(rollFiltered) < 0.01f) {
			rollRender = 0.0f;
		}
		return rollRender * FlightConfig.ROLL_SIGN;
	}

	/** Intensidad del temblor de cámara (0 = nada) a aplicar este frame. Es solo visual. */
	public static float nextShakeFactor() {
		float target = shakeFiltered + shakeBurst;
		shakeRender += (target - shakeRender) * 0.35f;
		if (shakeRender < 0.002f && target < 0.002f) {
			shakeRender = 0.0f;
		}
		return shakeRender;
	}

	// ------------------------------------------------------------------ Ticks

	public static void onStartTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			if (flying) {
				reset(mc);
			}
			return;
		}

		while (SupermanFlightClient.toggleKey.consumeClick()) {
			if (flying) {
				stop(player, 0.5, true);
			} else {
				start(player);
			}
		}

		while (SupermanFlightClient.brakeKey.consumeClick()) {
			if (flying) {
				onBrakeKey(mc, player);
			}
		}

		if (!flying || mc.isPaused()) {
			return;
		}

		if (mustStop(player)) {
			stop(player, 0.5, true);
			return;
		}

		step(mc, player);
	}

	public static void onEndTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}

		// Tras un aterrizaje heroico la cámara se queda un momento en tercera persona para verlo.
		if (cameraRestoreDelay > 0 && --cameraRestoreDelay == 0) {
			restoreCamera();
		}

		// Aterrizaje heroico: tocas el suelo en picada rápida.
		if (flying && FlightConfig.HEROIC_LANDING && player.verticalCollision && player.onGround()
			&& vel.y < -FlightConfig.HEROIC_MIN_IMPACT) {
			heroicLanding(mc, player, -vel.y);
			return;
		}

		if (flying) {
			// Si chocamos con algo, Minecraft pone a 0 la velocidad en ese eje: lo copiamos a nuestra velocidad.
			Vec3 after = player.getDeltaMovement();
			double nx = vel.x;
			double ny = vel.y;
			double nz = vel.z;
			if (player.horizontalCollision) {
				if (Math.abs(after.x) < 1.0E-5) {
					nx = 0.0;
				}
				if (Math.abs(after.z) < 1.0E-5) {
					nz = 0.0;
				}
			}
			if (player.verticalCollision) {
				if (Math.abs(after.y) < 1.0E-5) {
					ny = 0.0;
				}
				nx *= 0.95;
				nz *= 0.95;
			}
			vel = new Vec3(nx, ny, nz);
		}

		double speed = flying ? vel.length() : 0.0;
		updateCamera(mc, player, speed);

		updateSupersonic(mc, player, speed);
		spawnTrail(mc, player, speed);
	}

	// ------------------------------------------------------------------ Frenado en seco / aterrizaje heroico

	/** Tecla X: a velocidad frenas en seco; ya parado, inicias la picada del aterrizaje heroico (X otra vez la cancela). */
	private static void onBrakeKey(Minecraft mc, LocalPlayer player) {
		if (slamming) {
			slamming = false;
			return;
		}
		double speed = vel.length();
		if (speed < FlightConfig.SLAM_ARM_SPEED) {
			slamming = true;
			player.displayClientMessage(FlightText.slam(), true);
			return;
		}
		brakeTicks = FlightConfig.BRAKE_TICKS;
		player.displayClientMessage(FlightText.brake(), true);
		brakeBurst(mc, player, speed);
	}

	/** Nubes de frenado y una sacudida corta, más fuertes cuanto más rápido ibas. */
	private static void brakeBurst(Minecraft mc, LocalPlayer player, double speed) {
		if (mc.level == null) {
			return;
		}
		double power = Mth.clamp(speed / FlightConfig.BOOST_SPEED, 0.0, 1.0);
		Vec3 heading = vel.lengthSqr() > 1.0E-6 ? vel.normalize() : player.getLookAngle();
		RandomSource rnd = player.getRandom();
		double cx = player.getX() + heading.x * 1.2;
		double cy = player.getY() + 0.9 + heading.y * 1.2;
		double cz = player.getZ() + heading.z * 1.2;
		int count = 10 + (int) (power * 20.0);
		for (int i = 0; i < count; i++) {
			mc.level.addParticle(ParticleTypes.CLOUD, cx, cy, cz,
				rnd.nextGaussian() * 0.12 + heading.x * 0.25 * power,
				rnd.nextGaussian() * 0.12 + heading.y * 0.25 * power,
				rnd.nextGaussian() * 0.12 + heading.z * 0.25 * power);
		}
		shakeBurst = Math.max(shakeBurst, 0.3f + 0.5f * (float) power);
		fovExtra *= 0.4;
	}

	/** Impacto al tocar el suelo en picada: onda de polvo, sonido y sacudida. Sin daño de caída. */
	private static void heroicLanding(Minecraft mc, LocalPlayer player, double impact) {
		if (mc.level != null && FlightConfig.IMPACT_EFFECT) {
			double power = Mth.clamp((impact - FlightConfig.HEROIC_MIN_IMPACT)
				/ (FlightConfig.SLAM_SPEED - FlightConfig.HEROIC_MIN_IMPACT), 0.0, 1.0);
			BlockState below = mc.level.getBlockState(player.blockPosition().below());
			ParticleOptions dust = below.isAir() ? ParticleTypes.POOF : new BlockParticleOption(ParticleTypes.BLOCK, below);
			RandomSource rnd = player.getRandom();
			double x = player.getX();
			double y = player.getY() + 0.1;
			double z = player.getZ();

			// Anillo de trozos del bloque que pisas.
			int count = 18 + (int) (power * 42.0);
			for (int i = 0; i < count; i++) {
				double angle = (Math.PI * 2.0) * i / count + rnd.nextDouble() * 0.2;
				double sp = 0.10 + (0.12 + power * 0.30) * (0.5 + rnd.nextDouble() * 0.5);
				mc.level.addParticle(dust, x, y, z,
					Math.cos(angle) * sp, 0.04 + power * 0.18 * rnd.nextDouble(), Math.sin(angle) * sp);
			}
			// Onda de polvo.
			for (int i = 0; i < 14; i++) {
				double angle = (Math.PI * 2.0) * i / 14.0;
				double sp = 0.20 + power * 0.30;
				mc.level.addParticle(ParticleTypes.CLOUD, x, y, z, Math.cos(angle) * sp, 0.02, Math.sin(angle) * sp);
			}
			if (power > 0.4) {
				mc.level.addParticle(ParticleTypes.EXPLOSION, x, y + 0.3, z, 0.0, 0.0, 0.0);
			}
			mc.level.playLocalSound(x, y, z, IMPACT_SOUND, SoundSource.PLAYERS,
				0.5f + 0.4f * (float) power, 1.5f - 0.4f * (float) power, false);
			shakeBurst = 0.5f + 0.9f * (float) power;
		}

		FlightVisuals.startLanding(player.getUUID());
		stop(player, 0.0, false, true);
		player.displayClientMessage(FlightText.slam(), true);
	}

	// ------------------------------------------------------------------ Supersónico y estela

	/** Temblor de cámara a velocidad máxima y estampido sónico al cruzar la barrera del sonido. */
	private static void updateSupersonic(Minecraft mc, LocalPlayer player, double speed) {
		double start = FlightConfig.SUPERSONIC_SPEED;
		double full = FlightConfig.BOOST_SPEED;
		float target = flying ? (float) Mth.clamp((speed - start) / (full - start), 0.0, 1.0) : 0.0f;
		shakeFiltered += (target - shakeFiltered) * 0.15f;
		shakeBurst *= 0.92f;
		if (shakeBurst < 0.01f) {
			shakeBurst = 0.0f;
		}

		if (!FlightConfig.SONIC_BOOM_EFFECT) {
			return;
		}
		if (flying && sonicArmed && speed >= start) {
			sonicArmed = false;
			sonicBoom(mc, player);
		} else if (!sonicArmed && speed < start - 0.5) {
			sonicArmed = true;
		}
	}

	private static void sonicBoom(Minecraft mc, LocalPlayer player) {
		if (mc.level == null) {
			return;
		}
		Vec3 heading = vel.lengthSqr() > 1.0E-6 ? vel.normalize() : player.getLookAngle();
		mc.level.addParticle(ParticleTypes.SONIC_BOOM,
			player.getX() - heading.x * 1.5,
			player.getY() + 1.0 - heading.y * 1.5,
			player.getZ() - heading.z * 1.5,
			0.0, 0.0, 0.0);
		mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
			BOOM_SOUND, SoundSource.PLAYERS, 0.6f, 1.2f, false);
		shakeBurst = FlightConfig.BOOM_SHAKE_BURST;
		fovExtra += FlightConfig.BOOM_FOV_KICK;
	}

	/** Estela de energía y vapor detrás del jugador + motas de viento que pasan a toda velocidad. */
	private static void spawnTrail(Minecraft mc, LocalPlayer player, double speed) {
		if (!FlightConfig.TRAIL_ENABLED || !flying || mc.level == null || speed < FlightConfig.TRAIL_MIN_SPEED) {
			return;
		}

		Vec3 heading = vel.normalize();
		Vec3 cur = new Vec3(player.getX(), player.getY() + 0.9, player.getZ());
		Vec3 prev = new Vec3(player.xo, player.yo + 0.9, player.zo);
		Vec3 right = heading.cross(new Vec3(0.0, 1.0, 0.0));
		right = right.lengthSqr() > 1.0E-4 ? right.normalize() : new Vec3(1.0, 0.0, 0.0);

		double intensity = Mth.clamp((speed - FlightConfig.TRAIL_MIN_SPEED)
			/ (FlightConfig.BOOST_SPEED - FlightConfig.TRAIL_MIN_SPEED), 0.0, 1.0);
		boolean supersonic = speed >= FlightConfig.SUPERSONIC_SPEED;
		int steps = Mth.clamp((int) Math.ceil(speed / 0.8), 1, 6);
		RandomSource rnd = player.getRandom();

		// Repartimos las partículas a lo largo del camino recorrido este tick para que la estela sea continua.
		for (int i = 0; i < steps; i++) {
			Vec3 p = prev.lerp(cur, (i + 0.5) / steps);
			double bx = p.x - heading.x * 0.7;
			double by = p.y - heading.y * 0.7;
			double bz = p.z - heading.z * 0.7;

			// Hilo central de energía.
			mc.level.addParticle(ParticleTypes.END_ROD, bx, by, bz,
				-heading.x * 0.03, -heading.y * 0.03, -heading.z * 0.03);

			// Dos hilos de vapor que salen de los hombros.
			for (int side = -1; side <= 1; side += 2) {
				mc.level.addParticle(ParticleTypes.CLOUD,
					bx + right.x * 0.4 * side,
					by + right.y * 0.4 * side + 0.2,
					bz + right.z * 0.4 * side,
					0.0, 0.0, 0.0);
			}

			// A velocidad supersónica, chispas eléctricas alrededor.
			if (supersonic) {
				mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK,
					bx + rnd.nextGaussian() * 0.35,
					by + rnd.nextGaussian() * 0.35,
					bz + rnd.nextGaussian() * 0.35,
					0.0, 0.0, 0.0);
			}
		}

		// Motas de viento por delante: al volar a través de ellas se siente la velocidad (1ª y 3ª persona).
		if (speed > FlightConfig.WIND_MIN_SPEED) {
			int count = 1 + (int) (intensity * 3.0);
			for (int i = 0; i < count; i++) {
				double ahead = 6.0 + rnd.nextDouble() * 6.0;
				mc.level.addParticle(ParticleTypes.WHITE_ASH,
					cur.x + heading.x * ahead + rnd.nextGaussian() * 2.5,
					cur.y + heading.y * ahead + rnd.nextGaussian() * 1.6,
					cur.z + heading.z * ahead + rnd.nextGaussian() * 2.5,
					0.0, 0.0, 0.0);
			}
		}
	}

	// ------------------------------------------------------------------ Inicio / fin del vuelo

	private static void start(LocalPlayer player) {
		if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.isPassenger()
			|| player.isInWater() || player.isInLava() || player.isFallFlying()) {
			player.displayClientMessage(FlightText.cannot(), true);
			return;
		}

		Vec3 look = player.getLookAngle();
		Vec3 current = player.getDeltaMovement();
		if (player.onGround()) {
			// Despegue desde el suelo: impulso hacia arriba y un empujoncito hacia donde miras.
			Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
			horizontal = horizontal.lengthSqr() > 1.0E-4 ? horizontal.normalize().scale(0.12) : Vec3.ZERO;
			vel = new Vec3(horizontal.x, FlightConfig.TAKEOFF_IMPULSE, horizontal.z);
		} else {
			// Ya estabas en el aire: conservamos el impulso y amortiguamos la caída.
			vel = new Vec3(current.x, current.y * 0.3, current.z);
		}

		flying = true;
		slamming = false;
		brakeTicks = 0;
		cameraRestoreDelay = 0;
		flightTicks = 0;
		lastYaw = player.getYRot();
		player.setNoGravity(true);
		sendState(true);
		FlightVisuals.setFlying(player.getUUID(), true);
		enterCinematicCamera();
		player.displayClientMessage(FlightText.flightOn(), true);
	}

	/** @param momentum fracción de la velocidad que conservas al dejar de volar (0 = te quedas clavado). */
	private static void stop(LocalPlayer player, double momentum, boolean notify) {
		stop(player, momentum, notify, false);
	}

	/** @param delayCamera si es true la cámara tarda unos ticks en volver a tu vista (para ver el aterrizaje). */
	private static void stop(LocalPlayer player, double momentum, boolean notify, boolean delayCamera) {
		flying = false;
		slamming = false;
		brakeTicks = 0;
		player.setNoGravity(false);
		player.setDeltaMovement(vel.scale(momentum));
		vel = Vec3.ZERO;
		sendState(false);
		FlightVisuals.setFlying(player.getUUID(), false);
		if (delayCamera) {
			cameraRestoreDelay = FlightConfig.LANDING_CAMERA_TICKS;
		} else {
			restoreCamera();
		}
		if (notify) {
			player.displayClientMessage(FlightText.flightOff(), true);
		}
	}

	private static boolean mustStop(LocalPlayer player) {
		return !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isInWater()
			|| player.isInLava() || player.isFallFlying() || player.getAbilities().flying;
	}

	/** Limpia todo (al desconectarse, cambiar de mundo, etc.). */
	public static void reset(Minecraft mc) {
		if (flying && mc.player != null) {
			mc.player.setNoGravity(false);
		}
		flying = false;
		vel = Vec3.ZERO;
		rollFiltered = 0.0f;
		rollRender = 0.0f;
		shakeFiltered = 0.0f;
		shakeBurst = 0.0f;
		shakeRender = 0.0f;
		sonicArmed = true;
		slamming = false;
		brakeTicks = 0;
		cameraRestoreDelay = 0;
		restoreFov(mc);
		restoreCamera();
		FlightVisuals.clear();
	}

	private static void sendState(boolean state) {
		if (ClientPlayNetworking.canSend(FlightStatePayload.TYPE)) {
			ClientPlayNetworking.send(new FlightStatePayload(state));
		}
	}

	// ------------------------------------------------------------------ Vista de cámara

	/** Pasa a tercera persona (por detrás) recordando la vista anterior. */
	private static void enterCinematicCamera() {
		if (!FlightConfig.AUTO_THIRD_PERSON) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (previousCamera == null) {
			previousCamera = mc.options.getCameraType();
		}
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
	}

	/** Devuelve la cámara a la vista que tenías antes de volar. */
	private static void restoreCamera() {
		if (previousCamera != null) {
			Minecraft.getInstance().options.setCameraType(previousCamera);
			previousCamera = null;
		}
	}

	// ------------------------------------------------------------------ Física

	private static void step(Minecraft mc, LocalPlayer player) {
		Options o = mc.options;
		boolean fwd = o.keyUp.isDown();
		boolean back = o.keyDown.isDown();
		boolean boost = o.keySprint.isDown();
		boolean up = o.keyJump.isDown();
		boolean down = o.keyShift.isDown();

		flightTicks++;

		// Aterrizaje: tocas el suelo, sin empujar ni subir => se acaba el vuelo.
		if (flightTicks > 10 && player.onGround() && !fwd && !up) {
			stop(player, 0.0, true);
			return;
		}

		// Picada del aterrizaje heroico: caes recto hacia el suelo a toda velocidad (Espacio la cancela).
		if (slamming) {
			if (up) {
				slamming = false;
			} else {
				double vyDive = Math.max(vel.y - FlightConfig.SLAM_ACCEL, -FlightConfig.SLAM_SPEED);
				vel = new Vec3(vel.x * 0.7, vyDive, vel.z * 0.7);
				player.setDeltaMovement(vel);
				player.setNoGravity(true);
				player.fallDistance = 0;
				return;
			}
		}

		// Frenado en seco: la velocidad se corta en pocos ticks.
		if (brakeTicks > 0) {
			brakeTicks--;
			vel = vel.scale(FlightConfig.HARD_BRAKE);
			if (vel.lengthSqr() < 0.0004) {
				vel = Vec3.ZERO;
			}
			player.setDeltaMovement(vel);
			player.setNoGravity(true);
			player.fallDistance = 0;
			return;
		}

		Vec3 look = player.getLookAngle();
		double speed = vel.length();
		double max = boost ? FlightConfig.BOOST_SPEED : FlightConfig.CRUISE_SPEED;

		if (fwd) {
			Vec3 dir = look;
			// Pegado al suelo no intentes meterte dentro: usa solo la parte horizontal de la mirada.
			if (player.onGround() && dir.y < 0.0) {
				Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
				if (flat.lengthSqr() > 1.0E-4) {
					dir = flat.normalize();
				}
			}

			if (speed < max) {
				double headroom = 1.0 - speed / max;
				double accel = boost ? FlightConfig.BOOST_ACCEL : FlightConfig.ACCEL;
				speed = Math.min(max, speed + accel * (0.3 + 0.7 * headroom));
			} else {
				speed = Math.max(max, speed - 0.03);
			}

			// La dirección actual gira poco a poco hacia donde miras (más lento cuanto más rápido vas).
			Vec3 heading = (speed > 0.05 && vel.lengthSqr() > 1.0E-6) ? vel.normalize() : dir;
			double steer = Mth.clamp(FlightConfig.STEER_BASE / (1.0 + 0.6 * speed),
				FlightConfig.STEER_MIN, FlightConfig.STEER_MAX);
			Vec3 newHeading = heading.lerp(dir, steer);
			newHeading = newHeading.lengthSqr() > 1.0E-6 ? newHeading.normalize() : dir;
			vel = newHeading.scale(speed);
		} else if (back) {
			vel = vel.scale(FlightConfig.BRAKE);
		} else {
			// Inercia: a alta velocidad casi no frenas; a baja velocidad te quedas flotando.
			vel = vel.scale(speed > FlightConfig.HOVER_THRESHOLD ? FlightConfig.COAST_DRAG : FlightConfig.HOVER_DRAG);
		}

		// Empuje vertical (subir / bajar en vertical, ideal para flotar).
		double vy = vel.y;
		if (up && vy < FlightConfig.VERTICAL_MAX) {
			vy = Math.min(FlightConfig.VERTICAL_MAX, vy + FlightConfig.VERTICAL_THRUST);
		}
		if (down && vy > -FlightConfig.VERTICAL_MAX) {
			vy = Math.max(-FlightConfig.VERTICAL_MAX, vy - FlightConfig.VERTICAL_THRUST);
		}
		vel = new Vec3(vel.x, vy, vel.z);

		// Límite de seguridad.
		if (vel.length() > 6.0) {
			vel = vel.normalize().scale(6.0);
		}

		// Flotación estable: sin empuje y casi parado, te quedas completamente quieto en el aire.
		if (!fwd && !back && !up && !down && vel.lengthSqr() < 0.0004) {
			vel = Vec3.ZERO;
		}

		player.setDeltaMovement(vel);
		player.setNoGravity(true);
		player.fallDistance = 0;
	}

	// ------------------------------------------------------------------ Cámara (FOV + inclinación)

	private static void updateCamera(Minecraft mc, LocalPlayer player, double speed) {
		// Inclinación: cuanto más rápido giras la cámara, más te "recuestas" en la curva.
		float yaw = player.getYRot();
		float dYaw = Mth.wrapDegrees(yaw - lastYaw);
		lastYaw = yaw;

		float rollTarget = 0.0f;
		if (flying) {
			float raw = Mth.clamp(dYaw * FlightConfig.ROLL_PER_YAW, -FlightConfig.MAX_ROLL, FlightConfig.MAX_ROLL);
			float speedFactor = (float) Mth.clamp(speed / 1.2, 0.0, 1.0);
			rollTarget = raw * speedFactor;
		}
		rollFiltered += (rollTarget - rollFiltered) * 0.2f;

		// FOV dinámico: se abre con la velocidad (efecto de "túnel de velocidad").
		double targetExtra = flying ? Mth.clamp(speed * FlightConfig.FOV_PER_SPEED, 0.0, FlightConfig.FOV_MAX_EXTRA) : 0.0;
		fovExtra += (targetExtra - fovExtra) * 0.12;
		applyFov(mc);
	}

	private static void applyFov(Minecraft mc) {
		OptionInstance<Integer> fov = mc.options.fov();
		if (baseFov < 0) {
			if (fovExtra < 0.5) {
				return;
			}
			baseFov = fov.get();
		}
		if (!flying && fovExtra < 0.5) {
			restoreFov(mc);
			return;
		}
		int value = Mth.clamp((int) Math.round(baseFov + fovExtra), 30, 110);
		if (value < baseFov) {
			value = baseFov;
		}
		if (fov.get().intValue() != value) {
			fov.set(value);
		}
	}

	/** Devuelve el FOV que tenías antes de volar (para que no se quede guardado en las opciones). */
	public static void restoreFov(Minecraft mc) {
		if (baseFov >= 0) {
			mc.options.fov().set(baseFov);
			baseFov = -1;
		}
		fovExtra = 0.0;
	}
}
