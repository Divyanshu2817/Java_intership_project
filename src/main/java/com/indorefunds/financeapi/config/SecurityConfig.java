package com.indorefunds.financeapi.config;

import com.indorefunds.financeapi.security.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, ObjectMapper mapper,
                                           @Value("${app.rate-limit.requests-per-minute}") int apiLimit,
                                           @Value("${app.rate-limit.auth-requests-per-minute}") int authLimit) throws Exception {
        // Filters are created with "new" (not as beans) so Spring Boot does not register them a second time.
        http
            .csrf(AbstractHttpConfigurer::disable) // stateless bearer-token API: no cookies, so no CSRF surface
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h.referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").denyAll()
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) ->
                    ErrorResponseWriter.write(mapper, res, HttpStatus.UNAUTHORIZED, "Authentication is required", req.getRequestURI()))
                .accessDeniedHandler((req, res, ex) ->
                    ErrorResponseWriter.write(mapper, res, HttpStatus.FORBIDDEN, "You do not have permission to perform this action", req.getRequestURI())))
            .addFilterBefore(new RequestIdFilter(), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new RateLimitFilter(apiLimit, authLimit, mapper), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
