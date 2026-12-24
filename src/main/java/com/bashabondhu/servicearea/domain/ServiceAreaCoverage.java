package com.bashabondhu.servicearea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "service_area_coverage", uniqueConstraints =
        @UniqueConstraint(name = "uk_service_area_coverage_location", columnNames = "location_id"))
public class ServiceAreaCoverage {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "location_id", nullable = false)
    private UUID locationId;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "manager_id")
    private UUID managerId;
    @Column(name = "regional_operator_id")
    private UUID regionalOperatorId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ServiceAreaCoverage() {}

    public ServiceAreaCoverage(UUID locationId, boolean active, UUID managerId, UUID regionalOperatorId) {
        this.locationId = locationId;
        update(active, managerId, regionalOperatorId);
    }

    public ServiceAreaCoverage(UUID id, UUID locationId, boolean active, UUID managerId, UUID regionalOperatorId,
                               Instant createdAt, Instant updatedAt) {
        this(locationId, active, managerId, regionalOperatorId);
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void update(boolean active, UUID managerId, UUID regionalOperatorId) {
        this.active = active;
        this.managerId = managerId;
        this.regionalOperatorId = regionalOperatorId;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getLocationId() { return locationId; }
    public boolean isActive() { return active; }
    public UUID getManagerId() { return managerId; }
    public UUID getRegionalOperatorId() { return regionalOperatorId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
