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
 * Dos animaciones mientras el modo vuelo está activo, mezcladas según la velocidad:
 *  - IDLE (casi quieto): flotando de pie, brazos relajados y ligeramente separados, balanceo suave.
 *  - VOLANDO (en movimiento): cuerpo horizontal siguiendo hacia dónde miras, brazos extendidos hacia
 *    adelante, piernas juntas y cabeza levantada.
 * Ambas se mezclan suavemente con la animación normal al empezar y al terminar el vuelo.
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

		float k = FlightVisuals.advance(id, FlightVisuals.isFlying(id));
		if (k <= 0.0f) {
			return;
		}
		float ease = k * k * (3.0f - 2.0f * k);

		// m: 0 = idle (flotando), 1 = volando en movimiento.
		float m = FlightVisuals.advanceMove(id, FlightVisuals.moveTargetFor(entity));
		float me = m * m * (3.0f - 2.0f * m);

		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
		float t = ageInTicks;

		// lean: inclinación del cuerpo. Idle: casi de pie. Volando: 0 = de pie, PI/2 = horizontal, PI = picada.
		float pitch = entity.getXRot() * ((float) Math.PI / 180.0f);
		float leanFly = (float) (Math.PI / 2.0) + pitch;
		float leanIdle = 0.10f + 0.03f * Mth.sin(t * 0.07f);
		float lean = Mth.lerp(me, leanIdle, leanFly);
		float cos = Mth.cos(lean);
		float sin = Mth.sin(lean);

		float flySway = Mth.sin(t * 0.08f) * 0.04f;
		float idleA = Mth.sin(t * 0.07f);
		float idleB = Mth.sin(t * 0.07f + 1.6f);
		// Flotación suave de arriba a abajo (solo en idle), en píxeles del modelo.
		float bob = Mth.sin(t * 0.09f) * 0.9f * (1.0f - me);

		// Cuerpo
		model.body.xRot = Mth.lerp(ease, model.body.xRot, lean);
		model.body.yRot = Mth.lerp(ease, model.body.yRot, 0.0f);
		model.body.y = Mth.lerp(ease, model.body.y, bob);

		// Cabeza: en idle mira donde miras; volando continúa la línea del cuerpo, un poco levantada.
		float vanillaHeadX = model.head.xRot;
		float headIdle = vanillaHeadX + 0.04f * idleA;
		float headFly = lean - FlightConfig.HEAD_BEND;
		model.head.xRot = Mth.lerp(ease, vanillaHeadX, Mth.lerp(me, headIdle, headFly));
		model.head.y = Mth.lerp(ease, model.head.y, bob);
		model.hat.copyFrom(model.head);

		// Brazos: idle = caídos y apenas separados; volando = extendidos hacia adelante.
		float armRelIdleR = 0.10f + 0.06f * idleA;
		float armRelIdleL = 0.10f + 0.06f * idleB;
		float armRelFly = -(float) Math.PI + flySway;
		float armZIdle = 0.20f + 0.04f * idleA;
		float armZFly = FlightConfig.ARM_SPLAY;

		place(model.rightArm, ease, cos, sin, bob);
		place(model.leftArm, ease, cos, sin, bob);
		model.rightArm.xRot = Mth.lerp(ease, model.rightArm.xRot, lean + Mth.lerp(me, armRelIdleR, armRelFly));
		model.leftArm.xRot = Mth.lerp(ease, model.leftArm.xRot, lean + Mth.lerp(me, armRelIdleL, armRelFly));
		model.rightArm.yRot = Mth.lerp(ease, model.rightArm.yRot, 0.0f);
		model.leftArm.yRot = Mth.lerp(ease, model.leftArm.yRot, 0.0f);
		model.rightArm.zRot = Mth.lerp(ease, model.rightArm.zRot, Mth.lerp(me, armZIdle, armZFly));
		model.leftArm.zRot = Mth.lerp(ease, model.leftArm.zRot, -Mth.lerp(me, armZIdle - 0.02f * idleA + 0.02f * idleB, armZFly));

		// Piernas: idle = casi juntas con un pie ligeramente atrasado; volando = juntas y estiradas hacia atrás.
		float legIdleR = 0.08f + 0.05f * idleA;
		float legIdleL = -0.05f - 0.05f * idleA;
		float legFlyR = 0.04f + flySway;
		float legFlyL = 0.04f - flySway;
		place(model.rightLeg, ease, cos, sin, bob);
		place(model.leftLeg, ease, cos, sin, bob);
		model.rightLeg.xRot = Mth.lerp(ease, model.rightLeg.xRot, lean + Mth.lerp(me, legIdleR, legFlyR));
		model.leftLeg.xRot = Mth.lerp(ease, model.leftLeg.xRot, lean + Mth.lerp(me, legIdleL, legFlyL));
		model.rightLeg.yRot = Mth.lerp(ease, model.rightLeg.yRot, 0.0f);
		model.leftLeg.yRot = Mth.lerp(ease, model.leftLeg.yRot, 0.0f);
		model.rightLeg.zRot = Mth.lerp(ease, model.rightLeg.zRot, Mth.lerp(me, 0.04f, 0.0f));
		model.leftLeg.zRot = Mth.lerp(ease, model.leftLeg.zRot, -Mth.lerp(me, 0.04f, 0.0f));
	}

	/** Gira el punto de anclaje (y, z) de una extremidad para que siga al cuerpo inclinado, y le suma la flotación. */
	private static void place(ModelPart part, float ease, float cos, float sin, float bob) {
		float y = part.y;
		float z = part.z;
		part.y = Mth.lerp(ease, y, y * cos - z * sin + bob);
		part.z = Mth.lerp(ease, z, y * sin + z * cos);
	}
}
