package com.indorefunds.financeapi.security;

import com.indorefunds.financeapi.domain.Role;

/** Authenticated principal rebuilt from the JWT on every request (no DB hit). */
public record AuthUser(String username, Role role, Long customerId) {
}
