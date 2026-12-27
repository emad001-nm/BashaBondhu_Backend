package com.bashabondhu.auth.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthRateLimitService {
    private static final DefaultRedisScript<Long> INCREMENT_WINDOW = new DefaultRedisScript<>(
            "local n = redis.call('INCR', KEYS[1]); " +
            "if n == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]); end; " +
            "return n", Long.class);

    private final StringRedisTemplate redis;

    public AuthRateLimitService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void check(String action, String identity, int limit, Duration window) {
        String key = "rate:auth:" + action + ":" + digest(identity == null ? "unknown" : identity.trim().toLowerCase());
        Long attempts = redis.execute(INCREMENT_WINDOW, List.of(key), Long.toString(window.toSeconds()));
        if (attempts == null || attempts > limit) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Please wait and try again.");
        }
    }

    private static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
