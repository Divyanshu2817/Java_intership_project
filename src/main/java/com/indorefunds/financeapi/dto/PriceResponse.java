package com.indorefunds.financeapi.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Serializable because it is cached in Redis (JDK serialization). */
public record PriceResponse(LocalDate tradeDate, BigDecimal closePrice, boolean adjusted) implements Serializable {
}
