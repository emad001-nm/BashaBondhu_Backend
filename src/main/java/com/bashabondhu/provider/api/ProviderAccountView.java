package com.bashabondhu.provider.api;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import java.time.Instant;
import java.util.UUID;

public record ProviderAccountView(UUID id, String fullName, String email, String phone, Role role,
                                  AccountStatus status, boolean emailVerified, Instant createdAt) {}
