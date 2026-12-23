package com.bashabondhu.auth.api;

import com.bashabondhu.auth.domain.Role;
import java.time.Instant;
import java.util.UUID;

public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, AccountView user) {
    public record AccountView(UUID id, String fullName, String email, Role role, boolean emailVerified) {}
}
