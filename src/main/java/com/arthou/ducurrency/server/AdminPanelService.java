package com.arthou.ducurrency.server;

import com.arthou.ducurrency.data.CurrencySavedData;
import com.arthou.ducurrency.network.AdminPlayerEntry;
import com.arthou.ducurrency.network.ClientboundAdminPanelPayload;
import com.arthou.ducurrency.network.CurrencyNetwork;
import com.arthou.ducurrency.network.ServerboundAdminActionPayload;
import com.arthou.ducurrency.util.MoneyFormat;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class AdminPanelService {
    private AdminPanelService() {
    }

    public static void open(ServerPlayer admin) {
        if (!hasPermission(admin)) {
            admin.sendSystemMessage(Component.translatable("message.ducurrency.admin.denied"));
            return;
        }
        PacketDistributor.sendToPlayer(admin, new ClientboundAdminPanelPayload(snapshot(admin.server)));
    }

    public static void apply(ServerPlayer admin, ServerboundAdminActionPayload request) {
        if (!hasPermission(admin)) {
            admin.sendSystemMessage(Component.translatable("message.ducurrency.admin.denied"));
            return;
        }

        CurrencySavedData data = CurrencySavedData.get(admin.server);
        UUID sourceId = request.sourcePlayerId();
        if (!KnownPlayers.find(admin.server).contains(sourceId)) {
            failure(admin, "message.ducurrency.admin.unknown_player");
            return;
        }

        final long amountCents;
        try {
            if (request.amountReais() < 0 || (request.action() != ServerboundAdminActionPayload.Action.SET && request.amountReais() == 0)) {
                failure(admin, "message.ducurrency.admin.invalid_amount");
                return;
            }
            amountCents = Math.multiplyExact(request.amountReais(), 100L);
        } catch (ArithmeticException exception) {
            failure(admin, "message.ducurrency.admin.too_large");
            return;
        }

        try {
            switch (request.action()) {
                case SET -> data.setBalance(sourceId, amountCents);
                case ADD -> data.setBalance(sourceId, Math.addExact(data.getBalance(sourceId), amountCents));
                case REMOVE -> {
                    if (amountCents > data.getBalance(sourceId)) {
                        failure(admin, "message.ducurrency.admin.insufficient");
                        return;
                    }
                    data.setBalance(sourceId, data.getBalance(sourceId) - amountCents);
                }
                case TRANSFER -> {
                    Optional<UUID> targetId = findByName(admin.server, request.targetName());
                    if (targetId.isEmpty()) {
                        failure(admin, "message.ducurrency.admin.unknown_target");
                        return;
                    }
                    if (targetId.get().equals(sourceId)) {
                        failure(admin, "message.ducurrency.admin.same_player");
                        return;
                    }
                    long sourceBalance = data.getBalance(sourceId);
                    if (amountCents > sourceBalance) {
                        failure(admin, "message.ducurrency.admin.insufficient");
                        return;
                    }
                    long targetBalance = Math.addExact(data.getBalance(targetId.get()), amountCents);
                    data.setBalance(sourceId, sourceBalance - amountCents);
                    data.setBalance(targetId.get(), targetBalance);
                    syncIfOnline(admin.server, targetId.get());
                }
            }
        } catch (ArithmeticException exception) {
            failure(admin, "message.ducurrency.admin.too_large");
            return;
        }

        syncIfOnline(admin.server, sourceId);
        admin.sendSystemMessage(Component.translatable(
            "message.ducurrency.admin.success",
            request.action().name(), MoneyFormat.currency(amountCents), displayName(admin.server, sourceId)
        ));
        open(admin);
    }

    private static List<AdminPlayerEntry> snapshot(MinecraftServer server) {
        CurrencySavedData data = CurrencySavedData.get(server);
        Set<UUID> playerIds = KnownPlayers.find(server);
        List<AdminPlayerEntry> entries = new ArrayList<>(playerIds.size());
        for (UUID playerId : playerIds) {
            ServerPlayer online = server.getPlayerList().getPlayer(playerId);
            String name = online == null ? displayName(server, playerId) : online.getGameProfile().getName();
            entries.add(new AdminPlayerEntry(playerId, name, data.getBalance(playerId), online != null));
        }
        entries.sort(Comparator.comparing(AdminPlayerEntry::name, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private static Optional<UUID> findByName(MinecraftServer server, String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        for (UUID playerId : KnownPlayers.find(server)) {
            if (displayName(server, playerId).equalsIgnoreCase(name.trim())) {
                return Optional.of(playerId);
            }
        }
        return Optional.empty();
    }

    private static String displayName(MinecraftServer server, UUID playerId) {
        ServerPlayer online = server.getPlayerList().getPlayer(playerId);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        return server.getProfileCache().get(playerId)
            .map(GameProfile::getName)
            .orElse(playerId.toString().substring(0, 8));
    }

    private static void syncIfOnline(MinecraftServer server, UUID playerId) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            CurrencyNetwork.sync(player);
        }
    }

    private static boolean hasPermission(ServerPlayer player) {
        return player.createCommandSourceStack().hasPermission(2);
    }

    private static void failure(ServerPlayer admin, String translationKey) {
        admin.sendSystemMessage(Component.translatable(translationKey));
        open(admin);
    }
}
