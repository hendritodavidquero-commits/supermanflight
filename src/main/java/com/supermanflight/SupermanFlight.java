package com.supermanflight;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Parte "común" del mod (cliente + servidor).
 *
 * El vuelo en sí se calcula en el cliente (ver FlightController). El servidor solo:
 *  - sabe QUIÉN está volando para no aplicarle daño por caída;
 *  - avisa al resto de jugadores cercanos para que vean su postura de vuelo.
 */
public class SupermanFlight implements ModInitializer {
	public static final String MOD_ID = "supermanflight";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Etiqueta que se guarda en el jugador (dentro de su mundo) para darle el libro de guía solo una vez. */
	private static final String GUIDE_TAG = "supermanflight_guide";

	/** Jugadores que ahora mismo tienen el vuelo activado (según lo que avisa su cliente). */
	private static final Set<UUID> FLYING_PLAYERS = ConcurrentHashMap.newKeySet();

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		// Cliente -> servidor: "empiezo / dejo de volar".
		PayloadTypeRegistry.playC2S().register(FlightStatePayload.TYPE, FlightStatePayload.CODEC);
		// Servidor -> clientes: "este jugador vuela / ya no vuela".
		PayloadTypeRegistry.playS2C().register(FlightBroadcastPayload.TYPE, FlightBroadcastPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(FlightStatePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (payload.flying()) {
				FLYING_PLAYERS.add(player.getUUID());
			} else {
				FLYING_PLAYERS.remove(player.getUUID());
			}

			// Avisamos a los jugadores que tienen a este jugador a la vista.
			FlightBroadcastPayload out = new FlightBroadcastPayload(player.getUUID(), payload.flying());
			for (ServerPlayer other : PlayerLookup.tracking(player)) {
				if (ServerPlayNetworking.canSend(other, FlightBroadcastPayload.TYPE)) {
					ServerPlayNetworking.send(other, out);
				}
			}
		});

		// Cuando alguien empieza a ver a otro jugador, le decimos si está volando o no.
		EntityTrackingEvents.START_TRACKING.register((trackedEntity, viewer) -> {
			if (trackedEntity instanceof ServerPlayer tracked
				&& ServerPlayNetworking.canSend(viewer, FlightBroadcastPayload.TYPE)) {
				ServerPlayNetworking.send(viewer,
					new FlightBroadcastPayload(tracked.getUUID(), FLYING_PLAYERS.contains(tracked.getUUID())));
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

		// Al entrar por primera vez a un mundo, el jugador recibe el libro con la guía (en español e inglés).
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			if (player.getTags().contains(GUIDE_TAG)) {
				return;
			}
			player.addTag(GUIDE_TAG);
			ItemStack book = GuideBook.create();
			if (!player.getInventory().add(book)) {
				player.drop(book, false);
			}
			player.sendSystemMessage(Component.translatable("message.supermanflight.guide")
				.withStyle(ChatFormatting.AQUA));
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			FLYING_PLAYERS.remove(handler.player.getUUID()));

		LOGGER.info("Superman Flight cargado. ¡Arriba, arriba y lejos!");
	}
}
