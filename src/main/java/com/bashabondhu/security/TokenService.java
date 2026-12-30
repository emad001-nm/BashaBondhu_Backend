package com.bashabondhu.security;

import com.bashabondhu.auth.domain.UserAccount;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

@Service
public class TokenService {
    public record TokenPrincipal(UUID userId, int tokenVersion) {}
    private final SecretKey key;
    private final JwtProperties properties;

    public TokenService(JwtProperties properties) {
        this.properties = properties;
        String secret = properties.jwtSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be set to a base64-encoded key of at least 32 bytes.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("JWT_SECRET must be base64 encoded.", ex);
        }
        if (keyBytes.length < 32) throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes.");
        if (properties.accessTokenTtl() == null || properties.accessTokenTtl().isNegative()
                || properties.accessTokenTtl().isZero() || properties.accessTokenTtl().compareTo(Duration.ofHours(1)) > 0) {
            throw new IllegalStateException("JWT_ACCESS_TTL must be greater than zero and no longer than PT1H.");
        }
        if (properties.issuer() == null || properties.issuer().isBlank()
                || properties.audience() == null || properties.audience().isBlank()) {
            throw new IllegalStateException("JWT_ISSUER and JWT_AUDIENCE must be configured.");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    public String issue(UserAccount user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.issuer())
                .audience().add(properties.audience()).and()
                .subject(user.getId().toString())
                .claim("token_use", "access")
                .claim("token_version", user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTokenTtl())))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public TokenPrincipal principal(String token) {
        var claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.issuer())
                .requireAudience(properties.audience())
                .require("token_use", "access")
                .clockSkewSeconds(30)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (claims.getIssuedAt() == null || claims.getExpiration() == null
                || claims.getIssuedAt().toInstant().isAfter(Instant.now().plusSeconds(30))
                || claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new io.jsonwebtoken.MalformedJwtException("Required access token claims are missing or invalid.");
        }
        try {
            Object version = claims.get("token_version");
            if (!(version instanceof Number number) || number.intValue() < 0) {
                throw new io.jsonwebtoken.MalformedJwtException("Access token version is missing or invalid.");
            }
            return new TokenPrincipal(UUID.fromString(claims.getSubject()), number.intValue());
        } catch (IllegalArgumentException exception) {
            throw new io.jsonwebtoken.MalformedJwtException("Access token subject or version is invalid.", exception);
        }
    }
}
