package com.bashabondhu.servicearea.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Document(collection = "service_area_coverage")
public class ServiceAreaCoverage {
    @Id
    private UUID id;
    @Field("location_id")
    @Indexed(name = "uk_service_area_coverage_location", unique = true)
    private UUID locationId;
    private boolean active;
    @Field("coverage_status")
    private ServiceCoverageStatus status;
    @Field("manager_id")
    private UUID managerId;
    @Field("regional_operator_id")
    private UUID regionalOperatorId;
    @Field("created_at")
    private Instant createdAt;
    @Field("updated_at")
    private Instant updatedAt;

    protected ServiceAreaCoverage() {}

    public ServiceAreaCoverage(UUID locationId, boolean active, UUID managerId, UUID regionalOperatorId) {
        this.id = UUID.randomUUID();
        this.locationId = locationId;
        this.createdAt = Instant.now();
        update(active ? ServiceCoverageStatus.ACTIVE : ServiceCoverageStatus.NOT_AVAILABLE, managerId, regionalOperatorId);
    }

    public ServiceAreaCoverage(UUID id, UUID locationId, boolean active, UUID managerId, UUID regionalOperatorId,
                               Instant createdAt, Instant updatedAt) {
        this(locationId, active, managerId, regionalOperatorId);
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void update(boolean active, UUID managerId, UUID regionalOperatorId) {
        update(active ? ServiceCoverageStatus.ACTIVE : ServiceCoverageStatus.NOT_AVAILABLE, managerId, regionalOperatorId);
    }

    public void update(ServiceCoverageStatus status, UUID managerId, UUID regionalOperatorId) {
        this.status = Objects.requireNonNull(status, "Coverage status is required.");
        this.active = status == ServiceCoverageStatus.ACTIVE;
        this.managerId = managerId;
        this.regionalOperatorId = regionalOperatorId;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getLocationId() { return locationId; }
    public boolean isActive() { return active; }
    public ServiceCoverageStatus getStatus() {
        return status == null ? (active ? ServiceCoverageStatus.ACTIVE : ServiceCoverageStatus.NOT_AVAILABLE) : status;
    }
    public UUID getManagerId() { return managerId; }
    public UUID getRegionalOperatorId() { return regionalOperatorId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
