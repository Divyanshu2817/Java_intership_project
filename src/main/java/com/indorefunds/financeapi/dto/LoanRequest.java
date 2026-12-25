package com.indorefunds.financeapi.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanRequest(
        @NotNull Long customerId,
        @NotNull @DecimalMin("1000.00") @DecimalMax("100000000.00") BigDecimal principal,
        @NotNull @DecimalMin("0.10") @DecimalMax("40.00") BigDecimal annualInterestRate,
        @Min(1) @Max(360) int tenureMonths,
        @NotNull LocalDate startDate) {
}
