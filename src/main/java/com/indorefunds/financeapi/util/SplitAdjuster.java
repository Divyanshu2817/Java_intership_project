package com.indorefunds.financeapi.util;

import com.indorefunds.financeapi.domain.StockSplit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public final class SplitAdjuster {
    private SplitAdjuster() {}

    /** Divides a raw historical price by the product of every split that happened after its trade date. */
    public static BigDecimal adjust(BigDecimal rawClose, LocalDate tradeDate, List<StockSplit> splits) {
        BigDecimal factor = BigDecimal.ONE;
        for (StockSplit s : splits) {
            if (tradeDate.isBefore(s.getEffectiveDate())) factor = factor.multiply(s.getRatio());
        }
        return rawClose.divide(factor, 4, RoundingMode.HALF_UP);
    }
}
