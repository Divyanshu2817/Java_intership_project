package com.indorefunds.financeapi.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Source data mixes rupees, lakhs and crores ("5 lakh", "7.5L", "Rs 1,25,000", "2,25,458 Cr").
 * Everything is normalised to plain rupees before it is stored.
 */
public final class MoneyNormalizer {
    private static final Pattern PATTERN = Pattern.compile(
            "^\\s*(?:\u20B9|rs\\.?|inr)?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*(crore|crores|cr|lakh|lakhs|lac|lacs|l)?\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final BigDecimal LAKH = new BigDecimal("100000");
    private static final BigDecimal CRORE = new BigDecimal("10000000");

    private MoneyNormalizer() {}

    public static BigDecimal toRupees(String raw) {
        if (raw == null) throw new IllegalArgumentException("Amount is missing");
        Matcher m = PATTERN.matcher(raw);
        if (!m.matches()) throw new IllegalArgumentException("Unrecognised amount: " + raw);
        BigDecimal value = new BigDecimal(m.group(1).replace(",", ""));
        String unit = m.group(2) == null ? "" : m.group(2).toLowerCase();
        BigDecimal factor = switch (unit) {
            case "crore", "crores", "cr" -> CRORE;
            case "lakh", "lakhs", "lac", "lacs", "l" -> LAKH;
            default -> BigDecimal.ONE;
        };
        return value.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }
}
