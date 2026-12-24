package com.bashabondhu.location.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "locations", uniqueConstraints = @UniqueConstraint(name = "uk_locations_parent_code", columnNames = {"parent_id", "code"}),
        indexes = @Index(name = "ix_locations_parent_active_name", columnList = "parent_id, active, name"))
public class LocationNode {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "parent_id")
    private UUID parentId;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 40)
    private String code;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private LocationLevel level;
    @Column(nullable = false)
    private boolean active = true;
    /** Legacy column retained for existing databases; serviceability is now controlled by service-area coverage rules. */
    @Column(name = "service_available", nullable = false)
    private boolean serviceAvailable = false;
    @Column(name = "regional_operator_id")
    private UUID regionalOperatorId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LocationNode() {}
    public LocationNode(UUID parentId, String name, String code, LocationLevel level, UUID regionalOperatorId) {
        this.parentId = parentId;
        this.name = name;
        this.code = code;
        this.level = level;
        this.regionalOperatorId = regionalOperatorId;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public void update(String name, String code, UUID regionalOperatorId) {
        this.name = name;
        this.code = code;
        this.regionalOperatorId = regionalOperatorId;
    }
    public void setActive(boolean active) { this.active = active; }
    public UUID getId() { return id; }
    public UUID getParentId() { return parentId; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public LocationLevel getLevel() { return level; }
    public boolean isActive() { return active; }
    public UUID getRegionalOperatorId() { return regionalOperatorId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
