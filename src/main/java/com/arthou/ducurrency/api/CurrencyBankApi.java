package com.arthou.ducurrency.api;

import com.arthou.ducurrency.data.CurrencySavedData;
import com.arthou.ducurrency.network.CurrencyNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/**
 * Small server-thread API for in-game integrations such as the DuSMP Paybro app.
 * All amounts are whole Du$ values represented in cents.
 */
public final class CurrencyBankApi {
    private CurrencyBankApi() {
    }

    public record TransferResult(boolean success, String error, long senderBalanceCents, long recipientBalanceCents) {
        public static TransferResult failure(String error, long senderBalanceCents) {
            return new TransferResult(false, error, senderBalanceCents, 0L);
        }
    }

    public record BankTransaction(UUID id, long timestamp, UUID sender, UUID recipient, long amountCents,
                                  String kind, String description) {
    }

    public static long balance(MinecraftServer server, UUID playerId) {
        requireServerThread(server);
        return CurrencySavedData.get(server).getBalance(playerId);
    }

    /**
     * Newest first, limited to the retained journal of 10,000 successful transfers globally.
     * Negative offsets become zero; limits are clamped to 0..100. Results are immutable.
     */
    public static List<BankTransaction> history(MinecraftServer server, UUID playerId, int offset, int limit) {
        requireServerThread(server);
        if (playerId == null) {
            return List.of();
        }
        return CurrencySavedData.get(server).history(playerId, offset, limit).stream()
            .map(entry -> new BankTransaction(entry.id(), entry.timestamp(), entry.sender(), entry.recipient(),
                entry.amountCents(), entry.kind(), entry.description()))
            .toList();
    }

    public static TransferResult transfer(MinecraftServer server, UUID senderId, UUID recipientId, long amountCents) {
        return transfer(server, senderId, recipientId, amountCents, "transfer", "", UUID.randomUUID());
    }

    /**
     * Atomically records balances and a successful transfer in the same SavedData.
     * Amounts must be positive whole Du$ values (multiples of 100 cents).
     * Kind is nonblank and at most 32 characters; description is nonnull and at most 256 characters.
     * Retrying an identical operation returns its original result while its journal entry is retained.
     * After 10,000 newer successes evict an entry, its operation ID can be charged again.
     */
    public static TransferResult transfer(MinecraftServer server, UUID senderId, UUID recipientId, long amountCents,
                                          String kind, String description, UUID operationId) {
        requireServerThread(server);
        if (senderId == null || recipientId == null || senderId.equals(recipientId)) {
            return TransferResult.failure("invalid_recipient", senderId == null ? 0L : balance(server, senderId));
        }
        if (amountCents <= 0 || amountCents % 100 != 0) {
            return TransferResult.failure("invalid_amount", balance(server, senderId));
        }

        CurrencySavedData data = CurrencySavedData.get(server);
        long senderBalance = data.getBalance(senderId);
        if (operationId == null) {
            return TransferResult.failure("invalid_operation", senderBalance);
        }
        if (kind == null || kind.isBlank() || kind.length() > CurrencySavedData.MAX_KIND_LENGTH) {
            return TransferResult.failure("invalid_kind", senderBalance);
        }
        if (description == null || description.length() > CurrencySavedData.MAX_DESCRIPTION_LENGTH) {
            return TransferResult.failure("invalid_description", senderBalance);
        }

        CurrencySavedData.LedgerEntry prior = data.getTransaction(operationId);
        if (prior != null) {
            if (!prior.sender().equals(senderId) || !prior.recipient().equals(recipientId)
                || prior.amountCents() != amountCents || !prior.kind().equals(kind)
                || !prior.description().equals(description)) {
                return TransferResult.failure("operation_conflict", senderBalance);
            }
            return new TransferResult(true, "", prior.senderBalanceCents(), prior.recipientBalanceCents());
        }
        if (amountCents > senderBalance) {
            return TransferResult.failure("insufficient_balance", senderBalance);
        }

        final long recipientBalance;
        try {
            recipientBalance = Math.addExact(data.getBalance(recipientId), amountCents);
        } catch (ArithmeticException overflow) {
            return TransferResult.failure("amount_too_large", senderBalance);
        }

        long updatedSenderBalance = senderBalance - amountCents;
        data.recordTransfer(new CurrencySavedData.LedgerEntry(operationId, System.currentTimeMillis(), senderId,
            recipientId, amountCents, kind, description, updatedSenderBalance, recipientBalance));
        sync(server, senderId);
        sync(server, recipientId);
        return new TransferResult(true, "", updatedSenderBalance, recipientBalance);
    }

    private static void requireServerThread(MinecraftServer server) {
        if (!server.isSameThread()) {
            throw new IllegalStateException("Currency bank API must run on the server thread");
        }
    }

    private static void sync(MinecraftServer server, UUID playerId) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            CurrencyNetwork.sync(player);
        }
    }
}
