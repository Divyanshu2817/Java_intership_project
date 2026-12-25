package com.indorefunds.financeapi.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limiter per client IP (OWASP API #4: unrestricted resource consumption).
 * Login/registration get a much stricter budget to slow down credential stuffing and brute force.
 * For several app instances behind a load balancer, move the counters to Redis.
 */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MS = 60_000;

    private static final class Window {
        long start;
        int count;
        Window(long start) { this.start = start; }
        synchronized boolean tryAcquire(long now, int limit) {
            if (now - start >= WINDOW_MS) { start = now; count = 0; }
            return ++count <= limit;
        }
        synchronized boolean expired(long now) { return now - start >= 2 * WINDOW_MS; }
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int apiLimit;
    private final int authLimit;
    private final ObjectMapper mapper;

    public RateLimitFilter(int apiLimit, int authLimit, ObjectMapper mapper) {
        this.apiLimit = apiLimit;
        this.authLimit = authLimit;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !req.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        boolean auth = req.getRequestURI().startsWith("/api/auth/");
        long now = System.currentTimeMillis();
        if (windows.size() > 10_000) windows.values().removeIf(w -> w.expired(now));
        // getRemoteAddr on purpose: X-Forwarded-For is client controlled and would let attackers dodge the limit.
        String key = (auth ? "auth:" : "api:") + req.getRemoteAddr();
        Window w = windows.computeIfAbsent(key, k -> new Window(now));
        if (!w.tryAcquire(now, auth ? authLimit : apiLimit)) {
            res.setHeader("Retry-After", "60");
            ErrorResponseWriter.write(mapper, res, HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please slow down.", req.getRequestURI());
            return;
        }
        chain.doFilter(req, res);
    }
}
