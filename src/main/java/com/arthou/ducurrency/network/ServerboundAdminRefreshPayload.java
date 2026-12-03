package com.arthou.ducurrency.network;

import com.arthou.ducurrency.DuCurrency;
import com.arthou.ducurrency.server.AdminPanelService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundAdminRefreshPayload() implements CustomPacketPayload {
    public static final Type<ServerboundAdminRefreshPayload> TYPE = new Type<>(DuCurrency.id("admin_refresh"));
    public static final StreamCodec<FriendlyByteBuf, ServerboundAdminRefreshPayload> STREAM_CODEC =
        StreamCodec.unit(new ServerboundAdminRefreshPayload());

    @Override
    public Type<ServerboundAdminRefreshPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundAdminRefreshPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> AdminPanelService.open(player));
        }
    }
}
