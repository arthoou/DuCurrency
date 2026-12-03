package com.arthou.ducurrency.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CurrencySavedData extends SavedData {
    public static final int MAX_KIND_LENGTH = 32;
    public static final int MAX_DESCRIPTION_LENGTH = 256;
    private static final int MAX_JOURNAL_ENTRIES = 10_000;
    private static final int MAX_HISTORY_LIMIT = 100;
    private static final String DATA_NAME = "ducurrency_balances";
    private static final Factory<CurrencySavedData> FACTORY =
        new Factory<>(CurrencySavedData::new, CurrencySavedData::load);

    private final Map<UUID, Long> balances = new HashMap<>();
    // Oldest first. Eviction bounds history and the durable operation-ID deduplication window together.
    private final LinkedHashMap<UUID, LedgerEntry> journal = new LinkedHashMap<>();

    public record LedgerEntry(UUID id, long timestamp, UUID sender, UUID recipient, long amountCents,
                              String kind, String description, long senderBalanceCents, long recipientBalanceCents) {
    }

    public static CurrencySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public long getBalance(UUID playerId) {
        return balances.getOrDefault(playerId, 0L);
    }

    public Set<UUID> getKnownPlayerIds() {
        return Set.copyOf(balances.keySet());
    }

    public LedgerEntry getTransaction(UUID operationId) {
        return journal.get(operationId);
    }

    public List<LedgerEntry> history(UUID playerId, int offset, int limit) {
        int skip = Math.clamp(offset, 0, MAX_JOURNAL_ENTRIES);
        int count = Math.clamp(limit, 0, MAX_HISTORY_LIMIT);
        if (count == 0 || playerId == null) {
            return List.of();
        }
        List<LedgerEntry> result = new ArrayList<>(count);
        for (LedgerEntry entry : journal.sequencedValues().reversed()) {
            if (!entry.sender().equals(playerId) && !entry.recipient().equals(playerId)) {
                continue;
            }
            if (skip > 0) {
                skip--;
                continue;
            }
            result.add(entry);
            if (result.size() == count) {
                break;
            }
        }
        return List.copyOf(result);
    }

    /** Commits an already validated transfer on the server thread without an intermediate save point. */
    public void recordTransfer(LedgerEntry entry) {
        if (!validTransaction(entry) || journal.containsKey(entry.id())
            || getBalance(entry.sender()) < entry.amountCents()
            || getBalance(entry.sender()) - entry.amountCents() != entry.senderBalanceCents()
            || Math.addExact(getBalance(entry.recipient()), entry.amountCents()) != entry.recipientBalanceCents()) {
            throw new IllegalArgumentException("Invalid or duplicate bank transaction");
        }
        updateBalance(entry.sender(), entry.senderBalanceCents());
        updateBalance(entry.recipient(), entry.recipientBalanceCents());
        appendTransaction(entry);
        setDirty();
    }

    public void setBalance(UUID playerId, long cents) {
        if (cents < 0 || cents % 100 != 0) {
            throw new IllegalArgumentException("Balance must be a non-negative whole amount of reais");
        }

        updateBalance(playerId, cents);
        setDirty();
    }

    private void updateBalance(UUID playerId, long cents) {
        if (cents == 0) {
            balances.remove(playerId);
        } else {
            balances.put(playerId, cents);
        }
    }

    private void appendTransaction(LedgerEntry entry) {
        journal.put(entry.id(), entry);
        if (journal.size() > MAX_JOURNAL_ENTRIES) {
            journal.pollFirstEntry();
        }
    }

    private static boolean validTransaction(LedgerEntry entry) {
        if (entry == null || entry.id() == null || entry.sender() == null || entry.recipient() == null
            || entry.sender().equals(entry.recipient()) || entry.amountCents() <= 0 || entry.amountCents() % 100 != 0
            || entry.senderBalanceCents() < 0 || entry.senderBalanceCents() % 100 != 0
            || entry.recipientBalanceCents() < entry.amountCents() || entry.recipientBalanceCents() % 100 != 0
            || entry.kind() == null || entry.kind().isBlank() || entry.kind().length() > MAX_KIND_LENGTH
            || entry.description() == null || entry.description().length() > MAX_DESCRIPTION_LENGTH) {
            return false;
        }
        try {
            Math.addExact(entry.senderBalanceCents(), entry.amountCents());
            return true;
        } catch (ArithmeticException overflow) {
            return false;
        }
    }

    private static CurrencySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CurrencySavedData data = new CurrencySavedData();
        ListTag entries = tag.getList("balances", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (entry.hasUUID("player")) {
                long cents = entry.getLong("cents");
                cents -= cents % 100;
                if (cents > 0) {
                    data.balances.put(entry.getUUID("player"), cents);
                }
            }
        }
        ListTag ledger = tag.getList("ledger", Tag.TAG_COMPOUND);
        for (int i = Math.max(0, ledger.size() - MAX_JOURNAL_ENTRIES); i < ledger.size(); i++) {
            CompoundTag entry = ledger.getCompound(i);
            if (!entry.hasUUID("id") || !entry.hasUUID("sender") || !entry.hasUUID("recipient")
                || !entry.contains("timestamp", Tag.TAG_LONG) || !entry.contains("amountCents", Tag.TAG_LONG)
                || !entry.contains("senderBalanceCents", Tag.TAG_LONG)
                || !entry.contains("recipientBalanceCents", Tag.TAG_LONG)
                || !entry.contains("kind", Tag.TAG_STRING) || !entry.contains("description", Tag.TAG_STRING)) {
                continue;
            }
            LedgerEntry transaction = new LedgerEntry(entry.getUUID("id"), entry.getLong("timestamp"),
                entry.getUUID("sender"), entry.getUUID("recipient"), entry.getLong("amountCents"),
                entry.getString("kind"), entry.getString("description"), entry.getLong("senderBalanceCents"),
                entry.getLong("recipientBalanceCents"));
            if (validTransaction(transaction) && !data.journal.containsKey(transaction.id())) {
                data.appendTransaction(transaction);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        balances.forEach((playerId, cents) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", playerId);
            entry.putLong("cents", cents);
            entries.add(entry);
        });
        tag.put("balances", entries);
        ListTag ledger = new ListTag();
        for (LedgerEntry transaction : journal.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", transaction.id());
            entry.putLong("timestamp", transaction.timestamp());
            entry.putUUID("sender", transaction.sender());
            entry.putUUID("recipient", transaction.recipient());
            entry.putLong("amountCents", transaction.amountCents());
            entry.putString("kind", transaction.kind());
            entry.putString("description", transaction.description());
            entry.putLong("senderBalanceCents", transaction.senderBalanceCents());
            entry.putLong("recipientBalanceCents", transaction.recipientBalanceCents());
            ledger.add(entry);
        }
        tag.put("ledger", ledger);
        return tag;
    }
}
