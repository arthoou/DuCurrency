package com.arthou.ducurrency.network;

import com.arthou.ducurrency.DuCurrency;
import com.arthou.ducurrency.client.AdminPanelClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record ClientboundAdminPanelPayload(List<AdminPlayerEntry> players) implements CustomPacketPayload {
    public static final Type<ClientboundAdminPanelPayload> TYPE = new Type<>(DuCurrency.id("admin_panel"));
    public static final StreamCodec<FriendlyByteBuf, ClientboundAdminPanelPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, payload) -> {
            buffer.writeVarInt(payload.players.size());
            for (AdminPlayerEntry entry : payload.players) {
                buffer.writeUUID(entry.playerId());
                buffer.writeUtf(entry.name(), 64);
                buffer.writeVarLong(entry.balanceCents());
                buffer.writeBoolean(entry.online());
            }
        },
        buffer -> {
            int size = Math.min(buffer.readVarInt(), 10_000);
            List<AdminPlayerEntry> players = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                players.add(new AdminPlayerEntry(
                    buffer.readUUID(), buffer.readUtf(64), buffer.readVarLong(), buffer.readBoolean()
                ));
            }
            return new ClientboundAdminPanelPayload(List.copyOf(players));
        }
    );

    public ClientboundAdminPanelPayload {
        players = List.copyOf(players);
    }

    @Override
    public Type<ClientboundAdminPanelPayload> type() {
        return TYPE;
    }

    public static void handle(ClientboundAdminPanelPayload payload, IPayloadContext context) {
        if (FMLLoader.getDist() == Dist.CLIENT) {
            AdminPanelClientHandler.handle(payload, context);
        }
    }
}
