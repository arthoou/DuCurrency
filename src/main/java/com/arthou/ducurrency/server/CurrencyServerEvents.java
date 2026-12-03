package com.arthou.ducurrency.server;

import com.arthou.ducurrency.network.CurrencyNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class CurrencyServerEvents {
    private CurrencyServerEvents() {
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CurrencyNetwork.sync(player);
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CurrencyNetwork.sync(player);
        }
    }
}
