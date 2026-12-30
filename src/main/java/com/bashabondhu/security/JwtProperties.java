package com.bashabondhu.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "app.security")
public record JwtProperties(String jwtSecret, Duration accessTokenTtl, String allowedOrigins,
                            String issuer, String audience) {}
