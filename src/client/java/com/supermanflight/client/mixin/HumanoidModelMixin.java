package com.supermanflight.client.mixin;

import java.util.UUID;

import com.supermanflight.client.FlightConfig;
import com.supermanflight.client.FlightVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Animaciones del modo vuelo, mezcladas según la velocidad:
 *  - IDLE (casi quieto): flotando de pie y estable: balanceo suave de arriba a abajo, brazos relajados y
 *    separados, piernas juntas dejándose llevar hacia atrás.
 *  - VOLANDO (en movimiento): cuerpo horizontal que sigue tu trayectoria, brazos extendidos hacia adelante,
 *    piernas juntas y cabeza levantada.
 *  - ATERRIZAJE HEROICO: tras el impacto, pose agachada (una pierna adelante, un puño al suelo) que se levanta sola.
 * Todo se mezcla suavemente con la animación normal al empezar y al terminar.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
	private void supermanflight$flightPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
		float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {

		if (!FlightConfig.FLIGHT_POSE || !(entity instanceof Player)) {
			return;
		}
		UUID id = entity.getUUID();
		if (!FlightVisuals.isActive(id)) {
			return;
		}

		// En primera persona este modelo solo se usa para dibujar la mano (ver ItemInHandRendererMixin).
		Minecraft mc = Minecraft.getInstance();
		if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
			return;
		}

		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;

		// Valores originales de Minecraft (antes de tocar nada). Todo se calcula a partir de ellos.
		final float baseRArmY = model.rightArm.y;
		final float baseRArmZ = model.rightArm.z;
		final float baseLArmY = model.leftArm.y;
		final float baseLArmZ = model.leftArm.z;
		final float baseRLegY = model.rightLeg.y;
		final float baseRLegZ = model.rightLeg.z;
		final float baseLLegY = model.leftLeg.y;
		final float baseLLegZ = model.leftLeg.z;
		final float vanillaHeadX = model.head.xRot;

		float t = ageInTicks;
		float idleA = Mth.sin(t * 0.07f);
		float idleB = Mth.sin(t * 0.07f + 1.6f);

		// ---------------------------------------------------------------- Vuelo / idle
		float k = FlightVisuals.advance(id, FlightVisuals.isFlying(id));
		if (k > 0.0f) {
			float ease = k * k * (3.0f - 2.0f * k);

			// m: 0 = idle (flotando), 1 = volando en movimiento.
			float m = FlightVisuals.advanceMove(id, FlightVisuals.moveTargetFor(entity));
			float me = m * m * (3.0f - 2.0f * m);

			// Inclinación del cuerpo: sigue tu trayectoria real (si vas rápido) o hacia donde miras (si vas lento).
			double dx = entity.getX() - entity.xo;
			double dy = entity.getY() - entity.yo;
			double dz = entity.getZ() - entity.zo;
			double moved = Math.sqrt(dx * dx + dy * dy + dz * dz);
			float lookPitch = entity.getXRot() * ((float) Math.PI / 180.0f);
			float targetPitch = moved > 0.5 ? (float) Math.asin(Mth.clamp(-dy / moved, -1.0, 1.0)) : lookPitch;
			float pitch = FlightVisuals.smoothPitch(id, targetPitch);

			// lean: idle = casi de pie; volando: 0 = de pie, PI/2 = horizontal, PI = en picada con la cabeza abajo.
			float leanFly = (float) (Math.PI / 2.0) + pitch;
			float leanIdle = 0.10f + 0.03f * Mth.sin(t * 0.07f);
			float lean = Mth.lerp(me, leanIdle, leanFly);
			float cos = Mth.cos(lean);
			float sin = Mth.sin(lean);

			float flySway = Mth.sin(t * 0.08f) * 0.04f;
			// Flotación estable: sube y baja despacio (solo en idle), en píxeles del modelo.
			float bob = Mth.sin(t * 0.09f) * 1.6f * (1.0f - me);

			// Cuerpo
			model.body.xRot = Mth.lerp(ease, model.body.xRot, lean);
			model.body.yRot = Mth.lerp(ease, model.body.yRot, 0.0f);
			model.body.y = Mth.lerp(ease, model.body.y, bob);

			// Cabeza: en idle mira donde miras; volando continúa la línea del cuerpo, un poco levantada.
			float headIdle = vanillaHeadX + 0.04f * idleA;
			float headFly = lean - FlightConfig.HEAD_BEND;
			model.head.xRot = Mth.lerp(ease, vanillaHeadX, Mth.lerp(me, headIdle, headFly));
			model.head.y = Mth.lerp(ease, model.head.y, bob);

			// Brazos: idle = relajados y algo separados, ligeramente adelantados; volando = extendidos hacia adelante.
			float armRelIdleR = -0.12f + 0.05f * idleA;
			float armRelIdleL = -0.12f + 0.05f * idleB;
			float armRelFly = -(float) Math.PI + flySway;
			float armZIdle = 0.28f + 0.04f * idleA;
			float armZFly = FlightConfig.ARM_SPLAY;

			place(model.rightArm, baseRArmY, baseRArmZ, ease, cos, sin, bob);
			place(model.leftArm, baseLArmY, baseLArmZ, ease, cos, sin, bob);
			model.rightArm.xRot = Mth.lerp(ease, model.rightArm.xRot, lean + Mth.lerp(me, armRelIdleR, armRelFly));
			model.leftArm.xRot = Mth.lerp(ease, model.leftArm.xRot, lean + Mth.lerp(me, armRelIdleL, armRelFly));
			model.rightArm.yRot = Mth.lerp(ease, model.rightArm.yRot, 0.0f);
			model.leftArm.yRot = Mth.lerp(ease, model.leftArm.yRot, 0.0f);
			model.rightArm.zRot = Mth.lerp(ease, model.rightArm.zRot, Mth.lerp(me, armZIdle, armZFly));
			model.leftArm.zRot = Mth.lerp(ease, model.leftArm.zRot, -Mth.lerp(me, armZIdle - 0.02f * idleA + 0.02f * idleB, armZFly));

			// Piernas: idle = juntas, dejándose llevar un poco hacia atrás; volando = juntas y estiradas hacia atrás.
			float legIdleR = 0.14f + 0.04f * idleA;
			float legIdleL = 0.10f - 0.04f * idleA;
			float legFlyR = 0.04f + flySway;
			float legFlyL = 0.04f - flySway;
			place(model.rightLeg, baseRLegY, baseRLegZ, ease, cos, sin, bob);
			place(model.leftLeg, baseLLegY, baseLLegZ, ease, cos, sin, bob);
			model.rightLeg.xRot = Mth.lerp(ease, model.rightLeg.xRot, lean + Mth.lerp(me, legIdleR, legFlyR));
			model.leftLeg.xRot = Mth.lerp(ease, model.leftLeg.xRot, lean + Mth.lerp(me, legIdleL, legFlyL));
			model.rightLeg.yRot = Mth.lerp(ease, model.rightLeg.yRot, 0.0f);
			model.leftLeg.yRot = Mth.lerp(ease, model.leftLeg.yRot, 0.0f);
			model.rightLeg.zRot = Mth.lerp(ease, model.rightLeg.zRot, Mth.lerp(me, 0.04f, 0.0f));
			model.leftLeg.zRot = Mth.lerp(ease, model.leftLeg.zRot, -Mth.lerp(me, 0.04f, 0.0f));
		}

		// ---------------------------------------------------------------- Aterrizaje heroico
		float lw = FlightVisuals.landingFactor(id);
		if (lw > 0.0f) {
			float e = lw * lw * (3.0f - 2.0f * lw);
			float lean = 0.7f;
			float cos = Mth.cos(lean);
			float sin = Mth.sin(lean);
			float drop = 8.0f; // cuánto se agacha (píxeles del modelo)

			model.body.xRot = Mth.lerp(e, model.body.xRot, lean);
			model.body.yRot = Mth.lerp(e, model.body.yRot, 0.0f);
			model.body.y = Mth.lerp(e, model.body.y, drop);
			model.head.xRot = Mth.lerp(e, model.head.xRot, -0.15f);
			model.head.y = Mth.lerp(e, model.head.y, drop);

			// Un puño apoyado en el suelo y el otro brazo atrás, abierto, para equilibrarse.
			place(model.rightArm, baseRArmY, baseRArmZ, e, cos, sin, drop);
			place(model.leftArm, baseLArmY, baseLArmZ, e, cos, sin, drop);
			model.rightArm.xRot = Mth.lerp(e, model.rightArm.xRot, -0.2f);
			model.rightArm.zRot = Mth.lerp(e, model.rightArm.zRot, 0.1f);
			model.leftArm.xRot = Mth.lerp(e, model.leftArm.xRot, 0.9f);
			model.leftArm.zRot = Mth.lerp(e, model.leftArm.zRot, -0.35f);

			// Zancada: una pierna adelante flexionada y la otra estirada atrás.
			place(model.rightLeg, baseRLegY, baseRLegZ, e, cos, sin, drop);
			place(model.leftLeg, baseLLegY, baseLLegZ, e, cos, sin, drop);
			model.rightLeg.xRot = Mth.lerp(e, model.rightLeg.xRot, -1.25f);
			model.leftLeg.xRot = Mth.lerp(e, model.leftLeg.xRot, 0.9f);
			model.rightLeg.zRot = Mth.lerp(e, model.rightLeg.zRot, 0.0f);
			model.leftLeg.zRot = Mth.lerp(e, model.leftLeg.zRot, 0.0f);
		}

		model.hat.copyFrom(model.head);
	}

	/**
	 * Gira el punto de anclaje original (baseY, baseZ) de una extremidad para que siga al cuerpo inclinado,
	 * le suma un desplazamiento vertical y lo mezcla con el valor actual según el peso.
	 */
	private static void place(ModelPart part, float baseY, float baseZ, float weight, float cos, float sin, float offsetY) {
		part.y = Mth.lerp(weight, part.y, baseY * cos - baseZ * sin + offsetY);
		part.z = Mth.lerp(weight, part.z, baseY * sin + baseZ * cos);
	}
}
