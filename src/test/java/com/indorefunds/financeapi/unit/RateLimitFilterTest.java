package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.security.RateLimitFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private MockHttpServletResponse call(RateLimitFilter f, String uri, String ip) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", uri);
        req.setRequestURI(uri);
        req.setRemoteAddr(ip);
        MockHttpServletResponse res = new MockHttpServletResponse();
        f.doFilter(req, res, new MockFilterChain());
        return res;
    }

    @Test
    void blocksAfterLimitWith429AndRetryAfter() throws Exception {
        RateLimitFilter f = new RateLimitFilter(3, 2, new ObjectMapper());
        for (int i = 0; i < 3; i++) assertThat(call(f, "/api/stocks", "1.1.1.1").getStatus()).isEqualTo(200);
        MockHttpServletResponse blocked = call(f, "/api/stocks", "1.1.1.1");
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(blocked.getHeader("Retry-After")).isEqualTo("60");
        assertThat(blocked.getContentAsString()).contains("Too many requests");
    }

    @Test
    void authEndpointsHaveTheirOwnStricterBudget() throws Exception {
        RateLimitFilter f = new RateLimitFilter(100, 2, new ObjectMapper());
        assertThat(call(f, "/api/auth/login", "2.2.2.2").getStatus()).isEqualTo(200);
        assertThat(call(f, "/api/auth/login", "2.2.2.2").getStatus()).isEqualTo(200);
        assertThat(call(f, "/api/auth/login", "2.2.2.2").getStatus()).isEqualTo(429);
        assertThat(call(f, "/api/stocks", "2.2.2.2").getStatus()).isEqualTo(200);
    }

    @Test
    void limitsAreTrackedPerClientIp() throws Exception {
        RateLimitFilter f = new RateLimitFilter(1, 1, new ObjectMapper());
        assertThat(call(f, "/api/stocks", "3.3.3.3").getStatus()).isEqualTo(200);
        assertThat(call(f, "/api/stocks", "3.3.3.3").getStatus()).isEqualTo(429);
        assertThat(call(f, "/api/stocks", "4.4.4.4").getStatus()).isEqualTo(200);
    }

    @Test
    void nonApiPathsAreNotLimited() throws Exception {
        RateLimitFilter f = new RateLimitFilter(1, 1, new ObjectMapper());
        for (int i = 0; i < 5; i++) assertThat(call(f, "/swagger-ui/index.html", "5.5.5.5").getStatus()).isEqualTo(200);
    }
}
