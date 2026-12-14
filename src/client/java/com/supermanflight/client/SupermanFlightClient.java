package com.supermanflight.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.supermanflight.FlightBroadcastPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class SupermanFlightClient implements ClientModInitializer {
	/** Tecla para activar / desactivar el vuelo (G por defecto, se puede cambiar en Controles). */
	public static KeyMapping toggleKey;
	/** Frenado en seco (y, estando parado, aterrizaje heroico). X por defecto. */
	public static KeyMapping brakeKey;

	@Override
	public void onInitializeClient() {
		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.supermanflight.toggle",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_G,
			"key.categories.supermanflight"
		));

		brakeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.supermanflight.brake",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_X,
			"key.categories.supermanflight"
		));

		// El servidor nos avisa de quién vuela para dibujar su postura de vuelo.
		ClientPlayNetworking.registerGlobalReceiver(FlightBroadcastPayload.TYPE, (payload, context) ->
			FlightVisuals.setFlying(payload.playerId(), payload.flying()));

		ClientTickEvents.START_CLIENT_TICK.register(FlightController::onStartTick);
		ClientTickEvents.END_CLIENT_TICK.register(FlightController::onEndTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FlightController.reset(client));
		ClientLifecycleEvents.CLIENT_STOPPING.register(FlightController::restoreFov);
	}
}
