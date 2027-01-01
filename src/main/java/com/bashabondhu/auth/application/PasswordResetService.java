package com.bashabondhu.auth.application;

import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.security.AuthAuthorityCache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String GENERIC_MESSAGE = "If this email has an account, a recovery code has been sent.";
    private final UserAccountRepository users;
    private final StringRedisTemplate redis;
    private final PasswordEncoder encoder;
    private final AppsScriptOtpSender sender;
    private final AuthAuthorityCache authorityCache;
    @Value("${app.otp.ttl-seconds:600}") private long ttlSeconds;
    @Value("${app.otp.resend-seconds:60}") private long resendSeconds;

    public PasswordResetService(UserAccountRepository users, StringRedisTemplate redis,
                                PasswordEncoder encoder, AppsScriptOtpSender sender,
                                AuthAuthorityCache authorityCache) {
        this.users = users;
        this.redis = redis;
        this.encoder = encoder;
        this.sender = sender;
        this.authorityCache = authorityCache;
    }

    public String request(String rawEmail) {
        String email = normalize(rawEmail);
        String cooldownKey = "auth:password-reset:cooldown:" + email;
        Boolean accepted = redis.opsForValue().setIfAbsent(cooldownKey, "1", Duration.ofSeconds(resendSeconds));
        if (!Boolean.TRUE.equals(accepted)) throw new ConflictException("Please wait before requesting another recovery code.");
        if (users.findByEmailIgnoreCase(email).filter(user -> user.isActive()).isEmpty()) return GENERIC_MESSAGE;
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        String codeKey = "auth:password-reset:code:" + email;
        String attemptsKey = "auth:password-reset:attempts:" + email;
        redis.delete(attemptsKey);
        redis.opsForValue().set(codeKey, encoder.encode(code), Duration.ofSeconds(ttlSeconds));
        try {
            sender.send(email, code);
        } catch (RuntimeException exception) {
            redis.delete(codeKey);
            redis.delete(cooldownKey);
            throw exception;
        }
        return GENERIC_MESSAGE;
    }

    /**
     * Step 2: Verify the 6-digit OTP before revealing the new-password screen.
     * Consumes the OTP and returns a short-lived one-time resetToken stored in Redis.
     */
    public String verifyOtp(String rawEmail, String code) {
        String email = normalize(rawEmail);
        consumeAndCheckOtp(email, code);
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String resetToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String tokenKey = tokenKey(email, resetToken);
        redis.opsForValue().set(tokenKey, "1", Duration.ofSeconds(ttlSeconds));
        return resetToken;
    }

    public void confirm(String rawEmail, String code, String resetToken, String newPassword) {
        String email = normalize(rawEmail);
        boolean hasToken = resetToken != null && !resetToken.isBlank();
        if (hasToken) {
            String key = tokenKey(email, resetToken.trim());
            Boolean existed = redis.delete(key);
            if (!Boolean.TRUE.equals(existed)) {
                throw new ConflictException("Your verification session expired. Please request a new code.");
            }
        } else if (code != null && !code.isBlank()) {
            consumeAndCheckOtp(email, code.trim());
        } else {
            throw new ConflictException("Verify your 6-digit recovery code first.");
        }

        var user = users.findByEmailIgnoreCase(email)
                .filter(account -> account.isActive())
                .orElseThrow(() -> new ConflictException("The recovery code is invalid or expired."));
        user.updatePasswordHash(encoder.encode(newPassword));
        users.save(user);
        authorityCache.evict(user.getId());
        redis.delete("auth:password-reset:cooldown:" + email);
    }

    private void consumeAndCheckOtp(String email, String code) {
        String codeKey = "auth:password-reset:code:" + email;
        String stored = redis.opsForValue().get(codeKey);
        String attemptsKey = "auth:password-reset:attempts:" + email;
        if (stored == null) throw new ConflictException("The recovery code is invalid or expired.");
        Long attempts = redis.opsForValue().increment(attemptsKey);
        if (attempts != null && attempts == 1L) redis.expire(attemptsKey, Duration.ofSeconds(ttlSeconds));
        if (attempts == null || attempts > 5L || !encoder.matches(code, stored)) {
            if (attempts != null && attempts >= 5L) redis.delete(codeKey);
            throw new ConflictException("The recovery code is invalid or expired.");
        }
        redis.delete(codeKey);
        redis.delete(attemptsKey);
    }

    private static String tokenKey(String email, String token) {
        try {
            String digest = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
            return "auth:password-reset:token:" + email + ":" + digest;
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
