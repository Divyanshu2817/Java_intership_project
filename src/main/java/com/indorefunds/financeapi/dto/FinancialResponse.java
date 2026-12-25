package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.CompanyFinancial;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record FinancialResponse(int fiscalYear, BigDecimal revenueInr, BigDecimal netProfitInr, BigDecimal revenueLakhs, BigDecimal netProfitLakhs) {
    private static final BigDecimal LAKH = new BigDecimal("100000");

    public static FinancialResponse from(CompanyFinancial f) {
        return new FinancialResponse(f.getFiscalYear(), f.getRevenueInr(), f.getNetProfitInr(),
                f.getRevenueInr().divide(LAKH, 2, RoundingMode.HALF_UP), f.getNetProfitInr().divide(LAKH, 2, RoundingMode.HALF_UP));
    }
}
