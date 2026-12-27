package com.bashabondhu.auth.api;

import com.bashabondhu.auth.application.AuthService;
import com.bashabondhu.auth.application.PasswordResetService;
import jakarta.validation.constraints.Email;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final PasswordResetService passwordReset;

    public AuthController(AuthService authService, PasswordResetService passwordReset) { this.authService = authService; this.passwordReset = passwordReset; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) { return authService.register(request); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) { return authService.login(request); }

    @PostMapping("/password-reset/request")
    public Message passwordResetRequest(@Valid @RequestBody PasswordResetRequest request) {
        return new Message(passwordReset.request(request.email()));
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void passwordResetConfirm(@Valid @RequestBody PasswordResetConfirm request) {
        passwordReset.confirm(request.email(), request.otp(), request.newPassword());
    }

    @GetMapping("/me")
    public AuthResponse.AccountView me(@AuthenticationPrincipal UUID userId) { return authService.getAccount(userId); }

    @PatchMapping("/me")
    public AuthResponse.AccountView updateProfile(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody ProfileUpdate request) {
        return authService.updateProfile(userId, request.fullName(), request.phone());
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
    public record PasswordResetConfirm(@NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String otp,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {}
    public record Message(String message) {}
}
