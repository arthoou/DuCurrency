package com.arthou.ducurrency.command;

import com.arthou.ducurrency.data.CurrencySavedData;
import com.arthou.ducurrency.network.CurrencyNetwork;
import com.arthou.ducurrency.server.KnownPlayers;
import com.arthou.ducurrency.util.MoneyFormat;
import com.arthou.ducurrency.util.MoneyParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.HashMap;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CurrencyCommands {
    private static final DynamicCommandExceptionType INSUFFICIENT_BALANCE = new DynamicCommandExceptionType(
        player -> Component.translatable("command.ducurrency.error.insufficient", player)
    );
    private static final SimpleCommandExceptionType TOO_LARGE = new SimpleCommandExceptionType(
        Component.translatable("command.ducurrency.error.overflow")
    );
    private static final SimpleCommandExceptionType SELF_PIX = new SimpleCommandExceptionType(
        Component.translatable("command.ducurrency.error.self_pix")
    );

    private CurrencyCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("ducurrency")
            .then(Commands.literal("balance")
                .executes(context -> showOwnBalance(context.getSource()))
                .then(Commands.argument("player", EntityArgument.player())
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> showBalance(
                        context.getSource(), EntityArgument.getPlayer(context, "player")
                    ))))
            .then(Commands.literal("set")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("amount", StringArgumentType.word())
                        .executes(context -> setBalance(
                            context.getSource(),
                            EntityArgument.getPlayer(context, "player"),
                            StringArgumentType.getString(context, "amount")
                        )))))
            .then(Commands.literal("add")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("amount", StringArgumentType.word())
                        .executes(context -> addBalance(
                            context.getSource(),
                            EntityArgument.getPlayer(context, "player"),
                            StringArgumentType.getString(context, "amount")
                        )))))
            .then(Commands.literal("remove")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("amount", StringArgumentType.word())
                        .executes(context -> removeBalance(
                            context.getSource(),
                            EntityArgument.getPlayer(context, "player"),
                            StringArgumentType.getString(context, "amount")
                        ))))));

        dispatcher.register(Commands.literal("pix")
            .then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("amount", StringArgumentType.word())
                    .executes(context -> pix(
                        context.getSource(),
                        EntityArgument.getPlayer(context, "player"),
                        StringArgumentType.getString(context, "amount")
                    )))));

        dispatcher.register(Commands.literal("pay")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("amount", StringArgumentType.word())
                    .executes(context -> pay(
                        context.getSource(),
                        EntityArgument.getPlayer(context, "player"),
                        StringArgumentType.getString(context, "amount")
                    )))));

        dispatcher.register(Commands.literal("globalpay")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("amount", StringArgumentType.word())
                .executes(context -> globalPay(
                    context.getSource(), StringArgumentType.getString(context, "amount")
                ))));

        dispatcher.register(Commands.literal("removepay")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("players", EntityArgument.players())
                .then(Commands.argument("amount", StringArgumentType.word())
                    .executes(context -> removeBalances(
                        context.getSource(),
                        EntityArgument.getPlayers(context, "players"),
                        StringArgumentType.getString(context, "amount")
                    )))));

        dispatcher.register(Commands.literal("globalremove")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("amount", StringArgumentType.word())
                .executes(context -> globalRemove(
                    context.getSource(), StringArgumentType.getString(context, "amount")
                ))));
    }

    private static int showOwnBalance(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        long balance = data(source).getBalance(player.getUUID());
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.balance.self", MoneyFormat.currency(balance)
        ), false);
        return 1;
    }

    private static int showBalance(CommandSourceStack source, ServerPlayer target) {
        long balance = data(source).getBalance(target.getUUID());
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.balance.other", target.getDisplayName(), MoneyFormat.currency(balance)
        ), false);
        return 1;
    }

    private static int setBalance(CommandSourceStack source, ServerPlayer target, String input)
        throws CommandSyntaxException {
        long cents = MoneyParser.parseCents(input);
        CurrencySavedData data = data(source);
        data.setBalance(target.getUUID(), cents);
        CurrencyNetwork.sync(target);
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.set", target.getDisplayName(), MoneyFormat.currency(cents)
        ), true);
        return 1;
    }

    private static int addBalance(CommandSourceStack source, ServerPlayer target, String input)
        throws CommandSyntaxException {
        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        long current = data.getBalance(target.getUUID());
        final long updated;
        try {
            updated = Math.addExact(current, cents);
        } catch (ArithmeticException exception) {
            throw TOO_LARGE.create();
        }

        data.setBalance(target.getUUID(), updated);
        CurrencyNetwork.sync(target);
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.add",
            MoneyFormat.currency(cents), target.getDisplayName(), MoneyFormat.currency(updated)
        ), true);
        return 1;
    }

    private static int removeBalance(CommandSourceStack source, ServerPlayer target, String input)
        throws CommandSyntaxException {
        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        long current = data.getBalance(target.getUUID());
        if (cents > current) {
            throw INSUFFICIENT_BALANCE.create(target.getDisplayName());
        }

        long updated = current - cents;
        data.setBalance(target.getUUID(), updated);
        CurrencyNetwork.sync(target);
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.remove",
            MoneyFormat.currency(cents), target.getDisplayName(), MoneyFormat.currency(updated)
        ), true);
        return 1;
    }

    private static int pix(CommandSourceStack source, ServerPlayer target, String input)
        throws CommandSyntaxException {
        ServerPlayer sender = source.getPlayerOrException();
        if (sender.getUUID().equals(target.getUUID())) {
            throw SELF_PIX.create();
        }

        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        long senderBalance = data.getBalance(sender.getUUID());
        if (cents > senderBalance) {
            throw INSUFFICIENT_BALANCE.create(sender.getDisplayName());
        }

        long targetBalance;
        try {
            targetBalance = Math.addExact(data.getBalance(target.getUUID()), cents);
        } catch (ArithmeticException exception) {
            throw TOO_LARGE.create();
        }

        long senderUpdated = senderBalance - cents;
        data.setBalance(sender.getUUID(), senderUpdated);
        data.setBalance(target.getUUID(), targetBalance);
        CurrencyNetwork.sync(sender);
        CurrencyNetwork.sync(target);

        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.pix.sent",
            MoneyFormat.currency(cents), target.getDisplayName(), MoneyFormat.currency(senderUpdated)
        ), false);
        target.sendSystemMessage(Component.translatable(
            "command.ducurrency.pix.received",
            sender.getDisplayName(), MoneyFormat.currency(cents), MoneyFormat.currency(targetBalance)
        ));
        return 1;
    }

    private static int pay(CommandSourceStack source, ServerPlayer target, String input)
        throws CommandSyntaxException {
        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        long updated;
        try {
            updated = Math.addExact(data.getBalance(target.getUUID()), cents);
        } catch (ArithmeticException exception) {
            throw TOO_LARGE.create();
        }

        data.setBalance(target.getUUID(), updated);
        CurrencyNetwork.sync(target);
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.pay",
            MoneyFormat.currency(cents), target.getDisplayName(), MoneyFormat.currency(updated)
        ), true);
        target.sendSystemMessage(Component.translatable(
            "command.ducurrency.pay.received", MoneyFormat.currency(cents), MoneyFormat.currency(updated)
        ));
        return 1;
    }

    private static int globalPay(CommandSourceStack source, String input) throws CommandSyntaxException {
        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        Set<UUID> playerIds = KnownPlayers.find(source.getServer());
        Map<UUID, Long> updatedBalances = new HashMap<>();

        try {
            for (UUID playerId : playerIds) {
                updatedBalances.put(playerId, Math.addExact(data.getBalance(playerId), cents));
            }
        } catch (ArithmeticException exception) {
            throw TOO_LARGE.create();
        }

        updatedBalances.forEach(data::setBalance);
        for (ServerPlayer onlinePlayer : source.getServer().getPlayerList().getPlayers()) {
            CurrencyNetwork.sync(onlinePlayer);
            onlinePlayer.sendSystemMessage(Component.translatable(
                "command.ducurrency.globalpay.received",
                MoneyFormat.currency(cents), MoneyFormat.currency(data.getBalance(onlinePlayer.getUUID()))
            ));
        }

        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.globalpay", MoneyFormat.currency(cents), playerIds.size()
        ), true);
        return playerIds.size();
    }

    private static int removeBalances(
        CommandSourceStack source,
        Collection<ServerPlayer> targets,
        String input
    ) throws CommandSyntaxException {
        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        int changed = 0;
        for (ServerPlayer target : targets) {
            long current = data.getBalance(target.getUUID());
            long updated = Math.max(0L, current - cents);
            if (updated != current) {
                data.setBalance(target.getUUID(), updated);
                changed++;
            }
            CurrencyNetwork.sync(target);
        }

        int targetCount = targets.size();
        int changedCount = changed;
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.remove.multiple",
            MoneyFormat.currency(cents), targetCount, changedCount
        ), true);
        return targetCount;
    }

    private static int globalRemove(CommandSourceStack source, String input) throws CommandSyntaxException {
        long cents = MoneyParser.parsePositiveCents(input);
        CurrencySavedData data = data(source);
        Set<UUID> playerIds = KnownPlayers.find(source.getServer());
        int changed = 0;

        for (UUID playerId : playerIds) {
            long current = data.getBalance(playerId);
            long updated = Math.max(0L, current - cents);
            if (updated != current) {
                data.setBalance(playerId, updated);
                changed++;
            }
        }
        for (ServerPlayer onlinePlayer : source.getServer().getPlayerList().getPlayers()) {
            CurrencyNetwork.sync(onlinePlayer);
            onlinePlayer.sendSystemMessage(Component.translatable(
                "command.ducurrency.globalremove.received",
                MoneyFormat.currency(cents), MoneyFormat.currency(data.getBalance(onlinePlayer.getUUID()))
            ));
        }

        int totalPlayers = playerIds.size();
        int changedPlayers = changed;
        source.sendSuccess(() -> Component.translatable(
            "command.ducurrency.globalremove",
            MoneyFormat.currency(cents), totalPlayers, changedPlayers
        ), true);
        return totalPlayers;
    }

    private static CurrencySavedData data(CommandSourceStack source) {
        return CurrencySavedData.get(source.getServer());
    }
}
