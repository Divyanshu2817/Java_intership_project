package com.indorefunds.financeapi.service;

import com.indorefunds.financeapi.domain.AppUser;
import com.indorefunds.financeapi.domain.Role;
import com.indorefunds.financeapi.dto.*;
import com.indorefunds.financeapi.exception.ConflictException;
import com.indorefunds.financeapi.exception.ResourceNotFoundException;
import com.indorefunds.financeapi.repository.CustomerRepository;
import com.indorefunds.financeapi.repository.UserRepository;
import com.indorefunds.financeapi.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final CustomerRepository customers;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    /** Public self-registration always creates the least-privileged USER role. Admins promote users separately. */
    @Transactional
    public UserResponse register(RegisterRequest req) {
        if (users.existsByUsername(req.username())) throw new ConflictException("Username is already taken");
        AppUser u = new AppUser();
        u.setUsername(req.username());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setRole(Role.USER);
        return UserResponse.from(users.save(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        AppUser u = users.findByUsername(req.username()).orElse(null);
        if (u == null) {
            encoder.encode(req.password()); // burn the same CPU time as a real check (mitigates user enumeration by timing)
            throw new BadCredentialsException("Invalid username or password");
        }
        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        return new AuthResponse(jwt.generate(u), "Bearer", jwt.expirySeconds(), u.getRole().name(), u.getCustomerId());
    }

    @Transactional
    public UserResponse updateUser(Long id, AdminUserUpdate req) {
        AppUser u = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
        if (req.customerId() != null && !customers.existsById(req.customerId())) {
            throw new ResourceNotFoundException("Customer", req.customerId());
        }
        u.setRole(req.role());
        u.setCustomerId(req.customerId());
        return UserResponse.from(u);
    }
}
