package com.arthou.ducurrency.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyFormat {
    private static final Locale BRAZIL = Locale.forLanguageTag("pt-BR");

    private MoneyFormat() {
    }

    public static String currency(long cents) {
        return "Du$ " + number(cents);
    }

    public static String number(long cents) {
        NumberFormat formatter = NumberFormat.getNumberInstance(BRAZIL);
        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(0);
        return formatter.format(BigDecimal.valueOf(cents, 2));
    }

}
