package com.indorefunds.financeapi.dto;

public record AuthResponse(String token, String tokenType, long expiresInSeconds, String role, Long customerId) {
}
