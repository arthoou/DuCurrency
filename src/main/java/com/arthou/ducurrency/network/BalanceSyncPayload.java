package com.arthou.ducurrency.network;

import com.arthou.ducurrency.DuCurrency;
import com.arthou.ducurrency.client.ClientBalance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BalanceSyncPayload(long cents) implements CustomPacketPayload {
    public static final Type<BalanceSyncPayload> TYPE = new Type<>(DuCurrency.id("balance_sync"));
    public static final StreamCodec<FriendlyByteBuf, BalanceSyncPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, payload) -> buffer.writeVarLong(payload.cents),
        buffer -> new BalanceSyncPayload(buffer.readVarLong())
    );

    @Override
    public Type<BalanceSyncPayload> type() {
        return TYPE;
    }

    public static void handle(BalanceSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientBalance.set(payload.cents));
    }
}
