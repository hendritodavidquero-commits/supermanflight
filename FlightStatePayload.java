package com.example.supermanflight;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Cliente -> servidor: "estoy volando / dejé de volar". */
public record FlightStatePayload(boolean flying) implements CustomPayload {
    public static final Id<FlightStatePayload> ID =
            new Id<>(Identifier.of(SupermanFlight.MOD_ID, "flight_state"));

    public static final PacketCodec<RegistryByteBuf, FlightStatePayload> CODEC =
            PacketCodecs.BOOL.xmap(FlightStatePayload::new, FlightStatePayload::flying).cast();

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
