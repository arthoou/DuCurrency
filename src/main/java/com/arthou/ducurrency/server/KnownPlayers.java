package com.arthou.ducurrency.server;

import com.arthou.ducurrency.data.CurrencySavedData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public final class KnownPlayers {
    private KnownPlayers() {
    }

    public static Set<UUID> find(MinecraftServer server) {
        Set<UUID> playerIds = new HashSet<>(CurrencySavedData.get(server).getKnownPlayerIds());
        server.getPlayerList().getPlayers().forEach(player -> playerIds.add(player.getUUID()));

        Path playerDataDirectory = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        if (!Files.isDirectory(playerDataDirectory)) {
            return playerIds;
        }

        try (Stream<Path> files = Files.list(playerDataDirectory)) {
            files.filter(Files::isRegularFile)
                .map(path -> path.getFileName().toString())
                .filter(name -> name.endsWith(".dat"))
                .map(name -> name.substring(0, name.length() - 4))
                .forEach(name -> addUuid(playerIds, name));
        } catch (IOException ignored) {
            // Online players and already-known currency entries are still paid.
        }
        return playerIds;
    }

    private static void addUuid(Set<UUID> playerIds, String value) {
        try {
            playerIds.add(UUID.fromString(value));
        } catch (IllegalArgumentException ignored) {
            // Ignore files that are not named after a player UUID.
        }
    }
}
