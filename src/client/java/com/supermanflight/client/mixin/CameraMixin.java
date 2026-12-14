package com.supermanflight.client.mixin;

import com.supermanflight.client.FlightConfig;
import com.supermanflight.client.FlightController;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;

/**
 * Efectos de cámara del vuelo: inclinación (roll) en los giros y temblor a velocidad supersónica.
 * Son solo visuales: no cambian hacia dónde miras ni cómo se controla el vuelo.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	@Final
	private Quaternionf rotation;

	@Inject(method = "setRotation", at = @At("TAIL"), require = 0)
	private void supermanflight$applyFlightCamera(float yRot, float xRot, CallbackInfo ci) {
		float roll = FlightController.nextRenderRoll();
		if (roll != 0.0f) {
			this.rotation.rotateZ((float) Math.toRadians(roll));
		}

		float shake = FlightController.nextShakeFactor();
		if (shake > 0.0f) {
			double t = (System.nanoTime() / 1000L) / 1.0E6;
			float amp = FlightConfig.SHAKE_MAX_DEG * shake;
			float yawJitter = amp * (float) (Math.sin(t * 61.0) * 0.6 + Math.sin(t * 37.0 + 1.3) * 0.4);
			float pitchJitter = amp * (float) (Math.sin(t * 53.0 + 0.7) * 0.6 + Math.sin(t * 29.0 + 2.1) * 0.4);
			float rollJitter = amp * 0.6f * (float) (Math.sin(t * 43.0 + 2.9) * 0.6 + Math.sin(t * 23.0 + 0.4) * 0.4);
			this.rotation
				.rotateY((float) Math.toRadians(yawJitter))
				.rotateX((float) Math.toRadians(pitchJitter))
				.rotateZ((float) Math.toRadians(rollJitter));
		}
	}
}
