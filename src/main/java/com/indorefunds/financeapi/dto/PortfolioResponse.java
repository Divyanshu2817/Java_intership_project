package com.indorefunds.financeapi.dto;

import java.math.BigDecimal;
import java.util.List;

public record PortfolioResponse(Long customerId, String customerName, BigDecimal totalInvested, BigDecimal currentValue,
                                BigDecimal unrealizedPnl, List<HoldingView> holdings) {
}
