package com.bashabondhu.auth.application;

import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.bashabondhu.security.AuthAuthorityCache;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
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

    @Transactional
    public void confirm(String rawEmail, String code, String newPassword) {
        String email = normalize(rawEmail);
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
        var user = users.findByEmailIgnoreCase(email)
                .filter(account -> account.isActive())
                .orElseThrow(() -> new ConflictException("The recovery code is invalid or expired."));
        user.updatePasswordHash(encoder.encode(newPassword));
        users.save(user);
        authorityCache.evict(user.getId());
        redis.delete(codeKey);
        redis.delete(attemptsKey);
        redis.delete("auth:password-reset:cooldown:" + email);
    }

    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
