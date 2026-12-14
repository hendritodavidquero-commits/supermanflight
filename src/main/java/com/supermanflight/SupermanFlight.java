package com.supermanflight;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Parte "común" del mod (cliente + servidor).
 *
 * El vuelo en sí se calcula en el cliente (ver FlightController). El servidor solo
 * necesita saber QUIÉN está volando para no aplicarle daño por caída mientras vuela.
 */
public class SupermanFlight implements ModInitializer {
	public static final String MOD_ID = "supermanflight";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Jugadores que ahora mismo tienen el vuelo activado (según lo que avisa su cliente). */
	private static final Set<UUID> FLYING_PLAYERS = ConcurrentHashMap.newKeySet();

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		// El cliente avisa al servidor cuando empieza / termina de volar.
		PayloadTypeRegistry.playC2S().register(FlightStatePayload.TYPE, FlightStatePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(FlightStatePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (payload.flying()) {
				FLYING_PLAYERS.add(player.getUUID());
			} else {
				FLYING_PLAYERS.remove(player.getUUID());
			}
		});

		// Mientras vuelan, la distancia de caída se mantiene en 0 => sin daño por caída.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (UUID id : FLYING_PLAYERS) {
				ServerPlayer player = server.getPlayerList().getPlayer(id);
				if (player != null) {
					player.fallDistance = 0;
				}
			}
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			FLYING_PLAYERS.remove(handler.player.getUUID()));

		LOGGER.info("Superman Flight cargado. ¡Arriba, arriba y lejos!");
	}
}
