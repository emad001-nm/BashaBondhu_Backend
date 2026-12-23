package com.bashabondhu.auth.application;

import com.bashabondhu.auth.api.AuthResponse;
import com.bashabondhu.auth.api.LoginRequest;
import com.bashabondhu.auth.api.RegisterRequest;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.security.JwtProperties;
import com.bashabondhu.security.TokenService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final JwtProperties jwtProperties;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder,
                       TokenService tokenService, JwtProperties jwtProperties) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String phone = request.phone() == null || request.phone().isBlank() ? null : request.phone().trim();
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account already uses this email.");
        if (phone != null && users.existsByPhone(phone)) throw new ConflictException("An account already uses this phone number.");
        UserAccount user = users.save(new UserAccount(request.fullName().trim(), email, phone,
                passwordEncoder.encode(request.password()), Role.CUSTOMER));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount user = users.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse.AccountView getAccount(UUID id) {
        UserAccount user = users.findById(id).orElseThrow(() -> new NotFoundException("Account not found."));
        return accountView(user);
    }

    private AuthResponse response(UserAccount user) {
        return new AuthResponse(tokenService.issue(user), "Bearer", Instant.now().plus(jwtProperties.accessTokenTtl()), accountView(user));
    }

    private AuthResponse.AccountView accountView(UserAccount user) {
        return new AuthResponse.AccountView(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.isEmailVerified());
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
