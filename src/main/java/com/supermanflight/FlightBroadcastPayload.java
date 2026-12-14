package com.supermanflight;

import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquete servidor -> clientes: "este jugador está (o ya no está) volando", para que todos vean su postura. */
public record FlightBroadcastPayload(UUID playerId, boolean flying) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<FlightBroadcastPayload> TYPE =
		new CustomPacketPayload.Type<>(SupermanFlight.id("flight_broadcast"));

	public static final StreamCodec<RegistryFriendlyByteBuf, FlightBroadcastPayload> CODEC =
		StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, FlightBroadcastPayload::playerId,
			ByteBufCodecs.BOOL, FlightBroadcastPayload::flying,
			FlightBroadcastPayload::new
		);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
