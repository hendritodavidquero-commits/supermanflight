package com.supermanflight.client.mixin;

import com.supermanflight.client.FlightController;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;

/** Inclina (roll) la cámara en los giros mientras vuelas. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	@Final
	private Quaternionf rotation;

	@Inject(method = "setRotation", at = @At("TAIL"), require = 0)
	private void supermanflight$applyRoll(float yRot, float xRot, CallbackInfo ci) {
		float roll = FlightController.nextRenderRoll();
		if (roll != 0.0f) {
			this.rotation.rotateZ((float) Math.toRadians(roll));
		}
	}
}
