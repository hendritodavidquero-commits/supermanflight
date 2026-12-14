package com.supermanflight.client;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Qué jugadores están volando (tú y los demás) y los valores suavizados que usan las animaciones. */
public final class FlightVisuals {
	private FlightVisuals() {}

	private static final Set<UUID> FLYING = ConcurrentHashMap.newKeySet();
	/** Cuánto de "postura de vuelo" se muestra (0..1) para entrar y salir suavemente de la animación normal. */
	private static final Map<UUID, Float> BLEND = new ConcurrentHashMap<>();
	/** 0 = idle (flotando), 1 = volando en movimiento. */
	private static final Map<UUID, Float> MOVE = new ConcurrentHashMap<>();
	/** Inclinación suavizada del cuerpo (radianes, positivo = hacia abajo). */
	private static final Map<UUID, Float> PITCH = new ConcurrentHashMap<>();
	/** Momento (nanoTime) en que empezó la pose de aterrizaje heroico de cada jugador. */
	private static final Map<UUID, Long> LANDING = new ConcurrentHashMap<>();

	public static void setFlying(UUID id, boolean flying) {
		if (flying) {
			FLYING.add(id);
		} else {
			FLYING.remove(id);
		}
	}

	public static boolean isFlying(UUID id) {
		return FLYING.contains(id);
	}

	/** true si este jugador vuela o todavía está saliendo de alguna de las poses. */
	public static boolean isActive(UUID id) {
		return FLYING.contains(id) || BLEND.containsKey(id) || LANDING.containsKey(id);
	}

	/** Acerca la mezcla un paso hacia 1 (volando) o hacia 0 (no volando) y devuelve el nuevo valor. */
	public static float advance(UUID id, boolean target) {
		float current = BLEND.getOrDefault(id, 0.0f);
		float next = target
			? Math.min(1.0f, current + FlightConfig.POSE_BLEND_SPEED)
			: Math.max(0.0f, current - FlightConfig.POSE_BLEND_SPEED);
		if (next <= 0.0f) {
			BLEND.remove(id);
			MOVE.remove(id);
			PITCH.remove(id);
		} else {
			BLEND.put(id, next);
		}
		return next;
	}

	/** Objetivo idle(0) / volando(1) según la velocidad real del jugador (funciona también con otros jugadores). */
	public static float moveTargetFor(Entity entity) {
		double dx = entity.getX() - entity.xo;
		double dy = entity.getY() - entity.yo;
		double dz = entity.getZ() - entity.zo;
		double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
		return (float) Mth.clamp((speed - FlightConfig.IDLE_SPEED) / (FlightConfig.FLY_POSE_SPEED - FlightConfig.IDLE_SPEED), 0.0, 1.0);
	}

	/** Acerca la mezcla idle/volando hacia el objetivo y devuelve el nuevo valor (0 idle .. 1 volando). */
	public static float advanceMove(UUID id, float target) {
		float current = MOVE.getOrDefault(id, 0.0f);
		float step = FlightConfig.MOVE_BLEND_SPEED;
		float next = current < target ? Math.min(target, current + step) : Math.max(target, current - step);
		MOVE.put(id, next);
		return next;
	}

	/** Suaviza la inclinación del cuerpo para que no dé saltos (la primera vez empieza directamente en el objetivo). */
	public static float smoothPitch(UUID id, float target) {
		Float current = PITCH.get(id);
		float next = current == null ? target : current + (target - current) * 0.25f;
		PITCH.put(id, next);
		return next;
	}

	public static void startLanding(UUID id) {
		LANDING.put(id, System.nanoTime());
	}

	/** 0 = sin pose de aterrizaje; sube rápido a 1 al impactar y luego baja suavemente hasta 0. */
	public static float landingFactor(UUID id) {
		Long start = LANDING.get(id);
		if (start == null) {
			return 0.0f;
		}
		float seconds = (System.nanoTime() - start) / 1.0E9f;
		float total = FlightConfig.LANDING_POSE_SECONDS;
		if (seconds >= total) {
			LANDING.remove(id);
			return 0.0f;
		}
		float attack = 0.08f;
		return seconds < attack ? seconds / attack : 1.0f - (seconds - attack) / (total - attack);
	}

	public static void clear() {
		FLYING.clear();
		BLEND.clear();
		MOVE.clear();
		PITCH.clear();
		LANDING.clear();
	}
}
