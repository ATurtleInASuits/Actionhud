package com.auctionhud;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Parses and formats DonutSMP-style money amounts ($1.5K, $2M, $3.2B ...). */
public final class Money {
    private Money() {}

    private static final String[] SUFFIX = {"", "K", "M", "B", "T"};

    /** @return amount in whole dollars, or -1 if the text is not a valid amount. */
    public static long parse(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().toLowerCase(Locale.ROOT).replace("$", "").replace(",", "").replace(" ", "");
        if (s.isEmpty()) return -1;
        long mult = 1;
        switch (s.charAt(s.length() - 1)) {
            case 'k': mult = 1_000L; break;
            case 'm': mult = 1_000_000L; break;
            case 'b': mult = 1_000_000_000L; break;
            case 't': mult = 1_000_000_000_000L; break;
            default: break;
        }
        if (mult != 1) s = s.substring(0, s.length() - 1);
        if (!s.matches("[0-9]*\\.?[0-9]+|[0-9]+\\.")) return -1;
        try {
            BigDecimal v = new BigDecimal(s).multiply(BigDecimal.valueOf(mult)).setScale(0, RoundingMode.DOWN);
            if (v.compareTo(BigDecimal.valueOf(1_000_000_000_000_000L)) > 0) return -1;
            return v.longValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            return -1;
        }
    }

    /** Formats like the server does: $950, $1.5K, $2.25M, $3B ... */
    public static String format(long v) {
        if (v < 0) v = 0;
        if (v < 1000) return "$" + v;
        double x = v;
        int unit = 0;
        while (unit < SUFFIX.length - 1 && x >= 1000) {
            x /= 1000.0;
            unit++;
        }
        // rounding can push 999.999 up to 1000.00 -> promote to the next unit
        if (unit < SUFFIX.length - 1 && Math.round(x * 100.0) >= 100000) {
            x /= 1000.0;
            unit++;
        }
        return "$" + trim(x) + SUFFIX[unit];
    }

    private static String trim(double x) {
        String s = String.format(Locale.ROOT, "%.2f", x);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            s = s.replaceAll("\\.$", "");
        }
        return s;
    }
}
