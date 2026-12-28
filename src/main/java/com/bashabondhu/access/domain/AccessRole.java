package com.bashabondhu.access.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Document(collection = "access_roles")
public class AccessRole {
    @Id
    private UUID id;
    @Indexed(name = "uk_access_roles_name", unique = true)
    private String name;
    private String description;
    private Set<AccessPermission> permissions = new LinkedHashSet<>();
    @Field("created_at")
    private Instant createdAt;
    @Field("updated_at")
    private Instant updatedAt;

    protected AccessRole() {}

    public AccessRole(String name, String description, Set<AccessPermission> permissions) {
        this.id = UUID.randomUUID();
        this.name = normalize(name);
        this.description = clean(description);
        this.permissions = new LinkedHashSet<>(permissions);
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void update(String name, String description, Set<AccessPermission> permissions) {
        this.name = normalize(name);
        this.description = clean(description);
        this.permissions = new LinkedHashSet<>(permissions);
        this.updatedAt = Instant.now();
    }

    private static String normalize(String value) { return value.trim().replaceAll("\\s+", " "); }
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Set<AccessPermission> getPermissions() { return Set.copyOf(permissions); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
