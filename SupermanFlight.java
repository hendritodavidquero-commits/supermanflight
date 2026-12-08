package com.example.supermanflight;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lado común (servidor + singleplayer).
 * El movimiento lo calcula el cliente (igual que en vanilla); el servidor solo
 * necesita saber QUIÉN está volando para:
 *  - marcar la bandera "fall flying" (así los demás ven la pose horizontal y el
 *    anti-cheat vanilla no lo expulsa por "flying" ni por "moved too quickly"),
 *  - anular el daño por caída / choque mientras vuela.
 */
public class SupermanFlight implements ModInitializer {
    public static final String MOD_ID = "supermanflight";

    private static final Set<UUID> FLYING = ConcurrentHashMap.newKeySet();

    public static boolean isFlying(PlayerEntity player) {
        return FLYING.contains(player.getUuid());
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(FlightStatePayload.ID, FlightStatePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(FlightStatePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (payload.flying() && player.isAlive() && !player.isSpectator()) {
                FLYING.add(player.getUuid());
            } else {
                FLYING.remove(player.getUuid());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (!FLYING.contains(p.getUuid())) continue;
                if (!p.isAlive() || p.isSpectator() || p.hasVehicle()) {
                    FLYING.remove(p.getUuid());
                    continue;
                }
                p.fallDistance = 0.0F;
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p && isFlying(p)
                    && (source.isOf(DamageTypes.FALL) || source.isOf(DamageTypes.FLY_INTO_WALL))) {
                return false;
            }
            return true;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                FLYING.remove(handler.getPlayer().getUuid()));
    }
}
