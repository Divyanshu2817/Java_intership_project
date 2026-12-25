package com.indorefunds.financeapi.util;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class EmiCalculator {
    private static final MathContext MC = new MathContext(20);

    private EmiCalculator() {}

    /** Standard reducing-balance EMI: P*r*(1+r)^n / ((1+r)^n - 1), r = annualRate/1200. */
    public static BigDecimal emi(BigDecimal principal, BigDecimal annualRatePercent, int months) {
        if (months < 1) throw new IllegalArgumentException("months must be >= 1");
        BigDecimal r = annualRatePercent.divide(BigDecimal.valueOf(1200), MC);
        if (r.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        BigDecimal pow = BigDecimal.ONE.add(r).pow(months, MC);
        return principal.multiply(r).multiply(pow).divide(pow.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
    }
}
