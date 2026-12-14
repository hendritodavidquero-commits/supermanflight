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
 * Postura de vuelo estilo Superman: cuerpo horizontal siguiendo hacia dónde miras,
 * brazos extendidos hacia adelante, piernas juntas y cabeza levantada.
 * Se mezcla suavemente con la animación normal al empezar y al terminar el vuelo.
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

		// En primera persona no tocamos nada: el modelo solo se usa para dibujar tu mano.
		Minecraft mc = Minecraft.getInstance();
		if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
			return;
		}

		float k = FlightVisuals.advance(id, FlightVisuals.isFlying(id));
		if (k <= 0.0f) {
			return;
		}
		float ease = k * k * (3.0f - 2.0f * k);

		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;

		// lean: 0 = de pie, PI/2 = horizontal (mirando al frente), PI = en picada con la cabeza abajo.
		float lean = (float) (Math.PI / 2.0) + entity.getXRot() * ((float) Math.PI / 180.0f);
		float cos = Mth.cos(lean);
		float sin = Mth.sin(lean);
		float sway = Mth.sin(ageInTicks * 0.08f) * 0.04f;

		// Cuerpo
		model.body.xRot = Mth.lerp(ease, model.body.xRot, lean);
		model.body.yRot = Mth.lerp(ease, model.body.yRot, 0.0f);

		// Cabeza: continúa la línea del cuerpo, un poco levantada para mirar hacia adelante.
		model.head.xRot = Mth.lerp(ease, model.head.xRot, lean - FlightConfig.HEAD_BEND);
		model.hat.copyFrom(model.head);

		// Brazos: extendidos hacia adelante (en la dirección en que apunta la cabeza), apenas separados.
		float armX = lean - (float) Math.PI + sway;
		place(model.rightArm, ease, cos, sin);
		place(model.leftArm, ease, cos, sin);
		model.rightArm.xRot = Mth.lerp(ease, model.rightArm.xRot, armX);
		model.leftArm.xRot = Mth.lerp(ease, model.leftArm.xRot, armX);
		model.rightArm.yRot = Mth.lerp(ease, model.rightArm.yRot, 0.0f);
		model.leftArm.yRot = Mth.lerp(ease, model.leftArm.yRot, 0.0f);
		model.rightArm.zRot = Mth.lerp(ease, model.rightArm.zRot, FlightConfig.ARM_SPLAY);
		model.leftArm.zRot = Mth.lerp(ease, model.leftArm.zRot, -FlightConfig.ARM_SPLAY);

		// Piernas: juntas y estiradas hacia atrás, con un ligero vaivén.
		place(model.rightLeg, ease, cos, sin);
		place(model.leftLeg, ease, cos, sin);
		model.rightLeg.xRot = Mth.lerp(ease, model.rightLeg.xRot, lean + 0.04f + sway);
		model.leftLeg.xRot = Mth.lerp(ease, model.leftLeg.xRot, lean + 0.04f - sway);
		model.rightLeg.yRot = Mth.lerp(ease, model.rightLeg.yRot, 0.0f);
		model.leftLeg.yRot = Mth.lerp(ease, model.leftLeg.yRot, 0.0f);
		model.rightLeg.zRot = Mth.lerp(ease, model.rightLeg.zRot, 0.0f);
		model.leftLeg.zRot = Mth.lerp(ease, model.leftLeg.zRot, 0.0f);
	}

	/** Gira el punto de anclaje (y, z) de una extremidad alrededor del hombro/cadera para que siga al cuerpo inclinado. */
	private static void place(ModelPart part, float ease, float cos, float sin) {
		float y = part.y;
		float z = part.z;
		part.y = Mth.lerp(ease, y, y * cos - z * sin);
		part.z = Mth.lerp(ease, z, y * sin + z * cos);
	}
}
