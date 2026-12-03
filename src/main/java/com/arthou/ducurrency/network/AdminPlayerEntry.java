package com.arthou.ducurrency.network;

import java.util.UUID;

public record AdminPlayerEntry(UUID playerId, String name, long balanceCents, boolean online) {
}
