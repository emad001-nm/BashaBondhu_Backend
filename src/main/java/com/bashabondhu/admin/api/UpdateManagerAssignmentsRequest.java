package com.bashabondhu.admin.api;

import com.bashabondhu.admin.domain.ManagerPermission;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record UpdateManagerAssignmentsRequest(
        @NotNull Set<String> categorySlugs,
        @NotNull Set<String> regions,
        @NotNull Set<ManagerPermission> permissions) {}
