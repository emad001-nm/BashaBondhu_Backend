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
import com.bashabondhu.security.AuthAuthorityCache;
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
    private final AuthAuthorityCache authorityCache;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder,
                       TokenService tokenService, JwtProperties jwtProperties,
                       UserAccessRoleRepository accessRoles, ManagerProfileRepository managerProfiles,
                       AuthAuthorityCache authorityCache) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.jwtProperties = jwtProperties;
        this.accessRoles = accessRoles;
        this.managerProfiles = managerProfiles;
        this.authorityCache = authorityCache;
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
    public AuthResponse loginAdminWithGoogle(String verifiedEmail) {
        UserAccount user = users.findByEmailIgnoreCase(normalizeEmail(verifiedEmail))
                .filter(account -> account.isActive() && account.getRole() == Role.ADMIN)
                .orElseThrow(() -> new BadCredentialsException("This Google account is not authorized for admin access."));
        return response(user);
    }

    @Transactional
    public AuthResponse loginOrRegisterCustomerWithGoogle(GoogleIdTokenVerifier.VerifiedGoogleUser googleUser) {
        String email = normalizeEmail(googleUser.email());
        UserAccount existing = users.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (existing.getRole() != Role.CUSTOMER) {
                throw new BadCredentialsException("This Google account belongs to a staff or provider role. Sign in from the dedicated login screen.");
            }
            if (!existing.isActive()) {
                throw new BadCredentialsException("This account is not active. Please contact support.");
            }
            boolean changed = false;
            if (!existing.isEmailVerified()) {
                existing.setEmailVerified(true);
                changed = true;
            }
            if ((existing.getPhotoUrl() == null || existing.getPhotoUrl().isBlank()) && googleUser.pictureUrl() != null) {
                existing.updatePhotoUrl(googleUser.pictureUrl());
                changed = true;
            }
            if (changed) existing = users.save(existing);
            return response(existing);
        }
        String fallbackName = email.contains("@") ? email.substring(0, email.indexOf('@')) : "Customer";
        String displayName = googleUser.fullName() != null && !googleUser.fullName().isBlank()
                ? googleUser.fullName()
                : fallbackName;
        if (displayName.length() > 160) displayName = displayName.substring(0, 160);
        UserAccount created = new UserAccount(
                displayName,
                email,
                null,
                passwordEncoder.encode(UUID.randomUUID().toString()),
                Role.CUSTOMER);
        created.setEmailVerified(true);
        if (googleUser.pictureUrl() != null) {
            created.updatePhotoUrl(googleUser.pictureUrl());
        }
        created = users.save(created);
        return response(created);
    }

    @Transactional(readOnly = true)
    public AuthResponse.AccountView getAccount(UUID id) {
        UserAccount user = users.findById(id).orElseThrow(() -> new NotFoundException("Account not found."));
        return accountView(user);
    }

    @Transactional
    public AuthResponse.AccountView updateProfile(UUID id, String fullName, String phone) {
        UserAccount user = users.findById(id).orElseThrow(() -> new NotFoundException("Account not found."));
        String normalizedPhone = phone == null || phone.isBlank() ? null : phone.trim();
        if (normalizedPhone != null && !normalizedPhone.equals(user.getPhone()) && users.existsByPhone(normalizedPhone))
            throw new ConflictException("An account already uses this phone number.");
        user.updateProfile(fullName, normalizedPhone);
        user = users.save(user);
        return accountView(user);
    }

    @Transactional
    public AuthResponse.AccountView updatePhotoUrl(UUID id, String photoUrl) {
        UserAccount user = users.findById(id).orElseThrow(() -> new NotFoundException("Account not found."));
        user.updatePhotoUrl(photoUrl);
        user = users.save(user);
        return accountView(user);
    }

    @Transactional
    public void updatePassword(UUID id, String currentPassword, String newPassword) {
        UserAccount user = users.findById(id).orElseThrow(() -> new NotFoundException("Account not found."));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash()))
            throw new BadCredentialsException("Current password is incorrect.");
        user.updatePasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        authorityCache.evict(id);
    }

    private AuthResponse response(UserAccount user) {
        return new AuthResponse(tokenService.issue(user), "Bearer", Instant.now().plus(jwtProperties.accessTokenTtl()), accountView(user));
    }

    private AuthResponse.AccountView accountView(UserAccount user) {
        var permissions = new java.util.LinkedHashSet<String>();
        if (user.getRole() == Role.ADMIN) {
            for (AccessPermission permission : AccessPermission.values()) permissions.add(permission.name());
        } else {
            accessRoles.findPermissionsByUserId(user.getId()).forEach(permission -> permissions.add(permission.name()));
        }
        if (user.getRole() == Role.SERVICE_MANAGER) managerProfiles.findById(user.getId()).ifPresent(profile -> profile.getPermissions().forEach(permission -> permissions.add(switch (permission) {
            case BOOKINGS_VIEW -> "BOOKING_VIEW";
            case BOOKINGS_MANAGE -> "BOOKING_MANAGE";
            case BOOKING_ESCALATE -> "MANAGER_BOOKING_ESCALATE";
            case QUOTATIONS_REVIEW -> "QUOTATION_VIEW";
            case CUSTOMERS_VIEW -> "CUSTOMER_VIEW";
            case PROVIDERS_VIEW -> "PROVIDER_VIEW";
            case PROVIDER_REVIEW_RECOMMEND -> "MANAGER_PROVIDER_REVIEW_RECOMMEND";
            case PROVIDER_MISCONDUCT_ESCALATE -> "MANAGER_PROVIDER_MISCONDUCT_ESCALATE";
            case CUSTOMER_ABUSE_ESCALATE -> "MANAGER_CUSTOMER_ABUSE_ESCALATE";
            case SERVICES_VIEW -> "MANAGER_SERVICE_VIEW";
            case SERVICE_SUGGEST -> "MANAGER_SERVICE_SUGGEST";
            case SERVICE_DESCRIPTION_UPDATE -> "MANAGER_SERVICE_DESCRIPTION_UPDATE";
            case SERVICE_ACTIVATION_REQUEST -> "MANAGER_SERVICE_ACTIVATION_REQUEST";
            case PRICING_VIEW -> "MANAGER_PRICING_VIEW";
            case PRICING_SUGGEST -> "MANAGER_PRICING_SUGGEST";
            case PRICING_ADJUST -> "MANAGER_PRICING_ADJUST";
            case QUOTATIONS_MONITOR -> "MANAGER_QUOTATIONS_MONITOR";
            case QUOTATION_ESCALATE -> "MANAGER_QUOTATION_ESCALATE";
            case SERVICE_AREAS_VIEW -> "MANAGER_SERVICE_AREAS_VIEW";
            case SERVICE_AREA_EXPANSION_RECOMMEND -> "MANAGER_SERVICE_AREA_EXPANSION_RECOMMEND";
            case SCHEDULE_VIEW -> "MANAGER_SCHEDULE_VIEW";
            case MISSED_APPOINTMENT_ESCALATE -> "MANAGER_MISSED_APPOINTMENT_ESCALATE";
            case COMPLAINTS_MANAGE -> "DISPUTE_MANAGE";
            case COMPLAINTS_VIEW -> "MANAGER_COMPLAINTS_VIEW";
            case COMPLAINTS_ASSIGN -> "MANAGER_COMPLAINTS_ASSIGN";
            case COMPLAINTS_NOTE -> "MANAGER_COMPLAINTS_NOTE";
            case COMPLAINTS_ESCALATE -> "MANAGER_COMPLAINTS_ESCALATE";
            case REFUNDS_VIEW -> "MANAGER_REFUNDS_VIEW";
            case REFUNDS_RECOMMEND -> "MANAGER_REFUNDS_RECOMMEND";
            case REFUNDS_ESCALATE -> "MANAGER_REFUNDS_ESCALATE";
            case PROVIDER_PERFORMANCE_VIEW -> "MANAGER_PROVIDER_PERFORMANCE_VIEW";
            case REVENUE_REPORT_VIEW -> "MANAGER_REVENUE_REPORT_VIEW";
            case PROMOTIONS_VIEW -> "MANAGER_PROMOTIONS_VIEW";
            case PROMOTION_REQUEST -> "MANAGER_PROMOTION_REQUEST";
            case REPORTS_VIEW -> "REPORT_VIEW";
        })));
        return new AuthResponse.AccountView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getPhotoUrl(), user.getRole(), user.isEmailVerified(), Set.copyOf(permissions));
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
