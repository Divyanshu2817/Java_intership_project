package com.indorefunds.financeapi.dto;

import java.math.BigDecimal;

public record HoldingView(Long stockId, String symbol, String companyName, long quantity, BigDecimal avgBuyPrice,
                          BigDecimal lastPrice, BigDecimal investedValue, BigDecimal currentValue, BigDecimal unrealizedPnl) {
}
