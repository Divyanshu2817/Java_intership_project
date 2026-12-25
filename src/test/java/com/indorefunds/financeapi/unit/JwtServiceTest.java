package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.domain.AppUser;
import com.indorefunds.financeapi.domain.Role;
import com.indorefunds.financeapi.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes-long";

    private AppUser user() {
        AppUser u = new AppUser();
        u.setUsername("asha");
        u.setRole(Role.STAFF);
        u.setCustomerId(7L);
        return u;
    }

    @Test
    void roundTripKeepsSubjectRoleAndCustomerId() {
        JwtService svc = new JwtService(SECRET, 5);
        Claims c = svc.parse(svc.generate(user()));
        assertThat(c.getSubject()).isEqualTo("asha");
        assertThat(c.get("role", String.class)).isEqualTo("STAFF");
        assertThat(((Number) c.get("cid")).longValue()).isEqualTo(7L);
        assertThat(svc.expirySeconds()).isEqualTo(300);
    }

    @Test
    void shortSecretIsRejectedAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short", 5)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService svc = new JwtService(SECRET, 5);
        String token = svc.generate(user());
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        assertThatThrownBy(() -> svc.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = new JwtService("another-secret-that-is-also-32-bytes-long!!", 5).generate(user());
        assertThatThrownBy(() -> new JwtService(SECRET, 5).parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService svc = new JwtService(SECRET, -1);
        assertThatThrownBy(() -> svc.parse(svc.generate(user()))).isInstanceOf(JwtException.class);
    }
}
