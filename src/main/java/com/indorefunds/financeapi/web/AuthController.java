package com.indorefunds.financeapi.web;

import com.indorefunds.financeapi.dto.*;
import com.indorefunds.financeapi.security.Perms;
import com.indorefunds.financeapi.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {
    private final AuthService auth;

    @Operation(summary = "Self-register (always creates a USER)")
    @PostMapping("/api/auth/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(req));
    }

    @Operation(summary = "Log in and receive a JWT")
    @PostMapping("/api/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @Operation(summary = "Admin: change a user's role / link a user to a customer", security = @SecurityRequirement(name = "bearerAuth"))
    @PatchMapping("/api/admin/users/{id}")
    @PreAuthorize(Perms.ADMIN)
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody AdminUserUpdate req) {
        return auth.updateUser(id, req);
    }
}
