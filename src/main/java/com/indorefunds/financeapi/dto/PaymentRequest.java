package com.indorefunds.financeapi.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(@NotNull @DecimalMin("0.01") BigDecimal amount, @NotNull @PastOrPresent LocalDate paidDate) {
}
