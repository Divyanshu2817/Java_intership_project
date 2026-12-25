package com.indorefunds.financeapi.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record HoldingRequest(@NotNull Long stockId, @Min(1) @Max(100000000) long quantity, @NotNull @DecimalMin("0.0001") BigDecimal buyPrice) {
}
