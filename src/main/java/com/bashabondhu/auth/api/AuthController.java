package com.bashabondhu.auth.api;

import com.bashabondhu.auth.application.AuthService;
import com.bashabondhu.auth.application.PasswordResetService;
import com.bashabondhu.auth.application.AuthRateLimitService;
import jakarta.validation.constraints.Email;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
import java.util.UUID;
import java.time.Duration;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final PasswordResetService passwordReset;
    private final AuthRateLimitService rateLimits;
    private final com.bashabondhu.auth.application.ProfileImageStorage profileImages;
    private final com.bashabondhu.auth.application.GoogleIdTokenVerifier googleIdTokenVerifier;

    public AuthController(AuthService authService, PasswordResetService passwordReset, AuthRateLimitService rateLimits,
                          com.bashabondhu.auth.application.ProfileImageStorage profileImages,
                          com.bashabondhu.auth.application.GoogleIdTokenVerifier googleIdTokenVerifier) {
        this.authService = authService; this.passwordReset = passwordReset; this.rateLimits = rateLimits;
        this.profileImages = profileImages;
        this.googleIdTokenVerifier = googleIdTokenVerifier;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(cacheNames = "admin-overview", allEntries = true)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request, jakarta.servlet.http.HttpServletRequest http) {
        rateLimits.check("register", http.getRemoteAddr(), 5, Duration.ofHours(1));
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, jakarta.servlet.http.HttpServletRequest http) {
        rateLimits.check("login", http.getRemoteAddr() + ":" + request.email(), 10, Duration.ofMinutes(15));
        return authService.login(request);
    }

    @PostMapping("/google")
    @CacheEvict(cacheNames = "admin-overview", allEntries = true)
    public AuthResponse customerGoogleLogin(@Valid @RequestBody GoogleAdminLogin request,
                                            jakarta.servlet.http.HttpServletRequest http) {
        rateLimits.check("google-login", http.getRemoteAddr(), 15, Duration.ofMinutes(15));
        return authService.loginOrRegisterCustomerWithGoogle(googleIdTokenVerifier.verifiedUser(request.idToken()));
    }

    @PostMapping("/admin/google")
    public AuthResponse adminGoogleLogin(@Valid @RequestBody GoogleAdminLogin request,
                                         jakarta.servlet.http.HttpServletRequest http) {
        rateLimits.check("admin-google-login", http.getRemoteAddr(), 10, Duration.ofMinutes(15));
        return authService.loginAdminWithGoogle(googleIdTokenVerifier.verifiedEmail(request.idToken()));
    }

    @PostMapping("/password-reset/request")
    public Message passwordResetRequest(@Valid @RequestBody PasswordResetRequest request, jakarta.servlet.http.HttpServletRequest http) {
        String identity = http.getRemoteAddr() + ":" + request.email().trim().toLowerCase(java.util.Locale.ROOT);
        rateLimits.check("password-reset-req", identity, 10, Duration.ofMinutes(15));
        return new Message(passwordReset.request(request.email()));
    }

    @PostMapping("/password-reset/verify")
    public PasswordResetVerifyResponse passwordResetVerify(@Valid @RequestBody PasswordResetVerifyRequest request,
                                                           jakarta.servlet.http.HttpServletRequest http) {
        String identity = http.getRemoteAddr() + ":" + request.email().trim().toLowerCase(java.util.Locale.ROOT);
        rateLimits.check("password-reset-verify", identity, 15, Duration.ofMinutes(15));
        return new PasswordResetVerifyResponse(true, passwordReset.verifyOtp(request.email(), request.otp()));
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void passwordResetConfirm(@Valid @RequestBody PasswordResetConfirm request, jakarta.servlet.http.HttpServletRequest http) {
        String identity = http.getRemoteAddr() + ":" + request.email().trim().toLowerCase(java.util.Locale.ROOT);
        rateLimits.check("password-reset-confirm", identity, 15, Duration.ofMinutes(15));
        passwordReset.confirm(request.email(), request.otp(), request.resetToken(), request.newPassword());
    }

    @GetMapping("/me")
    public AuthResponse.AccountView me(@AuthenticationPrincipal UUID userId) { return authService.getAccount(userId); }

    @PatchMapping("/me")
    public AuthResponse.AccountView updateProfile(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody ProfileUpdate request) {
        return authService.updateProfile(userId, request.fullName(), request.phone());
    }

    @PostMapping(value = "/me/photo", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public AuthResponse.AccountView updatePhoto(@AuthenticationPrincipal UUID userId,
            @RequestPart("file") MultipartFile file) {
        String photoUrl = profileImages.upload(userId, file);
        return authService.updatePhotoUrl(userId, photoUrl);
    }

    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePassword(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody PasswordUpdate request) {
        authService.updatePassword(userId, request.currentPassword(), request.newPassword());
    }

    public record ProfileUpdate(@NotBlank @Size(max = 160) String fullName,
            @Pattern(regexp = "^$|^\\+?[0-9]{8,15}$", message = "Phone must contain 8 to 15 digits, with optional + prefix") String phone) {}
    public record PasswordUpdate(@NotBlank String currentPassword,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {}
    public record PasswordResetRequest(@NotBlank @Email @Size(max = 254) String email) {}
    public record PasswordResetVerifyRequest(@NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String otp) {}
    public record PasswordResetVerifyResponse(boolean verified, String resetToken) {}
    public record PasswordResetConfirm(@NotBlank @Email @Size(max = 254) String email,
            @Pattern(regexp = "^$|^[0-9]{6}$") String otp,
            @Size(max = 128) String resetToken,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {}
    public record Message(String message) {}
    public record GoogleAdminLogin(@NotBlank @Size(max = 8192) String idToken) {}
}
