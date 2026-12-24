package com.bashabondhu.admin.api;

import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.auth.domain.AccountStatus;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ManagerView(UUID id, String fullName, String email, String phone, AccountStatus status,
                          boolean emailVerified, Instant createdAt, Set<String> categorySlugs,
                          Set<String> regions, Set<ManagerPermission> permissions) {}
