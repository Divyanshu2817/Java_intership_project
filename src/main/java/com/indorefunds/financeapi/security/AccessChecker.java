package com.indorefunds.financeapi.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import java.util.Objects;

/** Object-level authorisation (prevents BOLA/IDOR, OWASP API #1). */
@Component("access")
public class AccessChecker {
    public boolean isOwner(Long customerId, Authentication auth) {
        return auth != null && auth.getPrincipal() instanceof AuthUser u && u.customerId() != null
                && Objects.equals(u.customerId(), customerId);
    }
}
