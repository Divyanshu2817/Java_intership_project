package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.Stock;
import java.math.BigDecimal;

public record StockResponse(Long id, String symbol, String companyName, String sector, BigDecimal lastPrice) {
    public static StockResponse from(Stock s, BigDecimal lastPrice) {
        return new StockResponse(s.getId(), s.getSymbol(), s.getCompanyName(), s.getSector(), lastPrice);
    }
}
