package com.bashabondhu.access.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "access_roles", uniqueConstraints = @UniqueConstraint(name = "uk_access_roles_name", columnNames = "name"))
public class AccessRole {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(length = 500)
    private String description;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "access_role_permissions", joinColumns = @JoinColumn(name = "role_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 48)
    private Set<AccessPermission> permissions = new LinkedHashSet<>();
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    protected AccessRole() {}
    public AccessRole(String name, String description, Set<AccessPermission> permissions) {
        this.name = normalize(name);
        this.description = clean(description);
        this.permissions = new LinkedHashSet<>(permissions);
    }
    public void update(String name, String description, Set<AccessPermission> permissions) {
        this.name = normalize(name);
        this.description = clean(description);
        this.permissions = new LinkedHashSet<>(permissions);
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    private static String normalize(String value) { return value.trim().replaceAll("\\s+", " "); }
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Set<AccessPermission> getPermissions() { return Set.copyOf(permissions); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
