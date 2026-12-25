package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.Role;
import jakarta.validation.constraints.NotNull;

public record AdminUserUpdate(@NotNull Role role, Long customerId) {
}
