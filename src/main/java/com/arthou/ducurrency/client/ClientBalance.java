package com.arthou.ducurrency.client;

public final class ClientBalance {
    private static long cents;

    private ClientBalance() {
    }

    public static long get() {
        return cents;
    }

    public static void set(long value) {
        cents = Math.max(0L, value);
    }
}
