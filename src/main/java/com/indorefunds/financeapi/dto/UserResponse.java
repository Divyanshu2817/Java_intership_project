package com.indorefunds.financeapi.dto;

import com.indorefunds.financeapi.domain.AppUser;

public record UserResponse(Long id, String username, String role, Long customerId) {
    public static UserResponse from(AppUser u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getRole().name(), u.getCustomerId());
    }
}
