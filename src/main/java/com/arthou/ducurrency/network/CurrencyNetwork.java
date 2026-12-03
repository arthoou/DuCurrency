package com.arthou.ducurrency.network;

import com.arthou.ducurrency.data.CurrencySavedData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class CurrencyNetwork {
    private static final String PROTOCOL_VERSION = "1";

    private CurrencyNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(BalanceSyncPayload.TYPE, BalanceSyncPayload.STREAM_CODEC, BalanceSyncPayload::handle);
        registrar.playToClient(
            ClientboundAdminPanelPayload.TYPE,
            ClientboundAdminPanelPayload.STREAM_CODEC,
            ClientboundAdminPanelPayload::handle
        );
        registrar.playToServer(
            ServerboundAdminActionPayload.TYPE,
            ServerboundAdminActionPayload.STREAM_CODEC,
            ServerboundAdminActionPayload::handle
        );
        registrar.playToServer(
            ServerboundAdminRefreshPayload.TYPE,
            ServerboundAdminRefreshPayload.STREAM_CODEC,
            ServerboundAdminRefreshPayload::handle
        );
    }

    public static void sync(ServerPlayer player) {
        long balance = CurrencySavedData.get(player.server).getBalance(player.getUUID());
        PacketDistributor.sendToPlayer(player, new BalanceSyncPayload(balance));
    }
}
