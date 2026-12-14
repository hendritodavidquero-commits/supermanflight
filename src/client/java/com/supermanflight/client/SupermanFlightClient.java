package com.supermanflight.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class SupermanFlightClient implements ClientModInitializer {
	/** Tecla para activar / desactivar el vuelo (G por defecto, se puede cambiar en Controles). */
	public static KeyMapping toggleKey;

	@Override
	public void onInitializeClient() {
		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.supermanflight.toggle",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_G,
			"key.categories.supermanflight"
		));

		ClientTickEvents.START_CLIENT_TICK.register(FlightController::onStartTick);
		ClientTickEvents.END_CLIENT_TICK.register(FlightController::onEndTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FlightController.reset(client));
		ClientLifecycleEvents.CLIENT_STOPPING.register(FlightController::restoreFov);
	}
}
