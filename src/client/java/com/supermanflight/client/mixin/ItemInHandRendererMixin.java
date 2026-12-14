package com.supermanflight.client.mixin;

import java.util.UUID;

import com.mojang.blaze3d.vertex.PoseStack;
import com.supermanflight.client.FlightConfig;
import com.supermanflight.client.FlightVisuals;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Primera persona: mientras vuelas se dibujan LOS DOS brazos (en vez de solo la mano principal),
 * igual que en segunda y tercera persona. Idle = brazos más bajos y relajados; volando = adelantados.
 * Mientras vuelas no se dibujan los objetos en la mano en primera persona.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

	@Shadow
	protected abstract void renderPlayerArm(PoseStack poseStack, MultiBufferSource buffer, int combinedLight,
		float equippedProgress, float swingProgress, HumanoidArm side);

	@Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true, require = 0)
	private void supermanflight$flightArms(float partialTicks, PoseStack poseStack,
		MultiBufferSource.BufferSource buffer, LocalPlayer player, int combinedLight, CallbackInfo ci) {

		if (!FlightConfig.FLIGHT_POSE || !FlightConfig.FIRST_PERSON_ARMS) {
			return;
		}
		UUID id = player.getUUID();
		if (!FlightVisuals.isFlying(id)) {
			return;
		}

		// m: 0 = idle (flotando), 1 = volando en movimiento (se actualiza aquí porque en 1ª persona no pasa por el modelo).
		float m = FlightVisuals.advanceMove(id, FlightVisuals.moveTargetFor(player));
		float me = m * m * (3.0f - 2.0f * m);

		float t = player.tickCount + partialTicks;
		float bob = Mth.sin(t * 0.09f) * 0.012f * (1.0f - me);
		float tremor = Mth.sin(t * 0.7f) * 0.002f * me;

		for (HumanoidArm side : new HumanoidArm[] { HumanoidArm.RIGHT, HumanoidArm.LEFT }) {
			float f = side == HumanoidArm.RIGHT ? 1.0f : -1.0f;
			float shiftX = -f * Mth.lerp(me, FlightConfig.FP_IDLE_X, FlightConfig.FP_FLY_X);
			float shiftY = Mth.lerp(me, FlightConfig.FP_IDLE_Y, FlightConfig.FP_FLY_Y) + bob + tremor;
			float shiftZ = Mth.lerp(me, FlightConfig.FP_IDLE_Z, FlightConfig.FP_FLY_Z);

			poseStack.pushPose();
			poseStack.translate(shiftX, shiftY, shiftZ);
			this.renderPlayerArm(poseStack, buffer, combinedLight, 0.0f, 0.0f, side);
			poseStack.popPose();
		}

		ci.cancel();
	}
}
