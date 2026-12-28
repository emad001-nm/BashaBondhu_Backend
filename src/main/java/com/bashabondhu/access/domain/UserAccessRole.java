package com.bashabondhu.access.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "user_access_roles")
@CompoundIndex(name = "uk_user_access_role", def = "{'user_id': 1, 'role_id': 1}", unique = true)
public class UserAccessRole {
    @Id
    private UUID id;
    @Field("user_id")
    private UUID userId;
    @Field("role_id")
    @Indexed(name = "ix_user_access_role_role")
    private UUID roleId;
    @Field("assigned_at")
    private Instant assignedAt;
    @Field("assigned_by")
    private UUID assignedBy;

    protected UserAccessRole() {}

    public UserAccessRole(UUID userId, UUID roleId, UUID assignedBy) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.roleId = roleId;
        this.assignedBy = assignedBy;
        this.assignedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public UUID getRoleId() { return roleId; }
    public Instant getAssignedAt() { return assignedAt; }
    public UUID getAssignedBy() { return assignedBy; }
}
