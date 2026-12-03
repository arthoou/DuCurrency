package com.arthou.ducurrency.util;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;

public final class MoneyParser {
    private static final SimpleCommandExceptionType INVALID_AMOUNT = new SimpleCommandExceptionType(
        Component.translatable("command.ducurrency.error.amount")
    );
    private static final SimpleCommandExceptionType TOO_LARGE = new SimpleCommandExceptionType(
        Component.translatable("command.ducurrency.error.overflow")
    );

    private MoneyParser() {
    }

    public static long parseCents(String input) throws CommandSyntaxException {
        if (!input.matches("\\d+")) {
            throw INVALID_AMOUNT.create();
        }

        try {
            return new BigDecimal(input).movePointRight(2).longValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw TOO_LARGE.create();
        }
    }

    public static long parsePositiveCents(String input) throws CommandSyntaxException {
        long cents = parseCents(input);
        if (cents == 0) {
            throw INVALID_AMOUNT.create();
        }
        return cents;
    }
}
