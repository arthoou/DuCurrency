package com.arthou.ducurrency.client;

import com.arthou.ducurrency.network.ClientboundAdminPanelPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class AdminPanelClientHandler {
    private AdminPanelClientHandler() {
    }

    public static void handle(ClientboundAdminPanelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen instanceof CurrencyAdminScreen screen) {
                screen.updatePlayers(payload.players());
            } else {
                minecraft.setScreen(new CurrencyAdminScreen(payload.players()));
            }
        });
    }
}
