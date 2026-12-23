package com.bashabondhu.admin.api;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import java.time.Instant;
import java.util.UUID;

public record AdminUserView(UUID id, String fullName, String email, String phone,
                            Role role, AccountStatus status, boolean emailVerified, Instant createdAt) {}
