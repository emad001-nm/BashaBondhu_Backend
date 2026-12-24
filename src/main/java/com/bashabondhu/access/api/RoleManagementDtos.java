package com.bashabondhu.access.api;

import com.bashabondhu.access.domain.AccessPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RoleManagementDtos {
    private RoleManagementDtos() {}
    public record SaveRoleRequest(@NotBlank @Size(max = 80) String name,
                                  @Size(max = 500) String description,
                                  @NotNull Set<AccessPermission> permissions,
                                  @NotBlank @Size(max = 500) String reason) {}
    public record AssignmentRequest(@NotNull UUID roleId, @NotNull Boolean assigned,
                                    @NotBlank @Size(max = 500) String reason) {}
    public record RoleView(UUID id, String name, String description, Set<AccessPermission> permissions,
                           long assignedUsers, Instant createdAt, Instant updatedAt) {}
    public record AssignmentView(UUID roleId, String roleName, Set<AccessPermission> permissions,
                                 Instant assignedAt, UUID assignedBy) {}
    public record UserRoleView(UUID userId, List<AssignmentView> roles) {}
    public record PermissionView(AccessPermission code, String group, String description) {}
}
