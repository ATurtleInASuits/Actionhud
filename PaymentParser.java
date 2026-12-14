package com.auctionhud;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Reads "Name paid you $1.5K" style server messages. The regex is configurable. */
public final class PaymentParser {
    public record Payment(String user, long amount) {}

    /** Named groups: user, amount. Anchored at the start so players cannot fake it with "x: Bob paid you ...". */
    public static final String DEFAULT_REGEX =
        "^(?:\\[[^\\]]{1,24}\\]\\s*)?(?<user>\\.?[A-Za-z0-9_]{2,17}) paid you \\$\\s*(?<amount>[0-9][0-9.,]*\\s?[kKmMbBtT]?)";

    private final Pattern pattern;

    public PaymentParser(String regex) {
        this.pattern = Pattern.compile(regex);
    }

    /** Falls back to the default regex if the configured one is broken. */
    public static PaymentParser safe(String regex) {
        try {
            return new PaymentParser(regex == null || regex.isBlank() ? DEFAULT_REGEX : regex);
        } catch (PatternSyntaxException e) {
            return new PaymentParser(DEFAULT_REGEX);
        }
    }

    public Payment parse(String line) {
        if (line == null) return null;
        Matcher m = pattern.matcher(line.trim());
        if (!m.find()) return null;
        String user;
        String amountText;
        try {
            user = m.group("user");
            amountText = m.group("amount");
        } catch (IllegalArgumentException e) {
            return null; // regex has no such named group
        }
        long amount = Money.parse(amountText);
        if (user == null || amount <= 0) return null;
        return new Payment(user, amount);
    }
}
