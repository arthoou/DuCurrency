package com.arthou.ducurrency.network;

import com.arthou.ducurrency.DuCurrency;
import com.arthou.ducurrency.server.AdminPanelService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record ServerboundAdminActionPayload(
    UUID sourcePlayerId,
    String targetName,
    Action action,
    long amountReais
) implements CustomPacketPayload {
    public static final Type<ServerboundAdminActionPayload> TYPE = new Type<>(DuCurrency.id("admin_action"));
    public static final StreamCodec<FriendlyByteBuf, ServerboundAdminActionPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, payload) -> {
            buffer.writeUUID(payload.sourcePlayerId);
            buffer.writeUtf(payload.targetName, 64);
            buffer.writeVarInt(payload.action.ordinal());
            buffer.writeVarLong(payload.amountReais);
        },
        buffer -> new ServerboundAdminActionPayload(
            buffer.readUUID(),
            buffer.readUtf(64),
            Action.fromNetwork(buffer.readVarInt()),
            buffer.readVarLong()
        )
    );

    @Override
    public Type<ServerboundAdminActionPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundAdminActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> AdminPanelService.apply(player, payload));
        }
    }

    public enum Action {
        SET,
        ADD,
        REMOVE,
        TRANSFER;

        private static Action fromNetwork(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : SET;
        }
    }
}
