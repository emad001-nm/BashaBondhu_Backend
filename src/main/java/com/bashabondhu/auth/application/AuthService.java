package com.bashabondhu.auth.application;

import com.bashabondhu.auth.api.AuthResponse;
import com.bashabondhu.auth.api.LoginRequest;
import com.bashabondhu.auth.api.RegisterRequest;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.access.persistence.UserAccessRoleRepository;
import com.bashabondhu.access.domain.AccessPermission;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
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
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final JwtProperties jwtProperties;
    private final UserAccessRoleRepository accessRoles;
    private final ManagerProfileRepository managerProfiles;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder,
                       TokenService tokenService, JwtProperties jwtProperties,
                       UserAccessRoleRepository accessRoles, ManagerProfileRepository managerProfiles) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.jwtProperties = jwtProperties;
        this.accessRoles = accessRoles;
        this.managerProfiles = managerProfiles;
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
        var permissions = new java.util.LinkedHashSet<String>();
        accessRoles.findPermissionsByUserId(user.getId()).forEach(permission -> permissions.add(permission.name()));
        if (user.getRole() == Role.ADMIN) for (AccessPermission permission : AccessPermission.values()) permissions.add(permission.name());
        managerProfiles.findById(user.getId()).ifPresent(profile -> profile.getPermissions().forEach(permission -> permissions.add(switch (permission) {
            case BOOKINGS_VIEW -> "BOOKING_VIEW";
            case BOOKINGS_MANAGE -> "BOOKING_MANAGE";
            case QUOTATIONS_REVIEW -> "QUOTATION_VIEW";
            case CUSTOMERS_VIEW -> "CUSTOMER_VIEW";
            case PROVIDERS_VIEW -> "PROVIDER_VIEW";
            case COMPLAINTS_MANAGE -> "DISPUTE_MANAGE";
            case REPORTS_VIEW -> "REPORT_VIEW";
        })));
        return new AuthResponse.AccountView(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.isEmailVerified(), Set.copyOf(permissions));
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
