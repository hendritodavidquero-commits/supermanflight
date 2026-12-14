package com.supermanflight;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquete cliente -> servidor: "estoy volando" (true) / "ya no vuelo" (false). */
public record FlightStatePayload(boolean flying) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<FlightStatePayload> TYPE =
		new CustomPacketPayload.Type<>(SupermanFlight.id("flight_state"));

	public static final StreamCodec<RegistryFriendlyByteBuf, FlightStatePayload> CODEC =
		StreamCodec.composite(ByteBufCodecs.BOOL, FlightStatePayload::flying, FlightStatePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
