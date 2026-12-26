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
@Table(name = "provider_area_availability", uniqueConstraints =
        @UniqueConstraint(name = "uk_provider_area_availability_provider_location", columnNames = {"provider_id", "location_id"}))
public class ProviderAreaAvailability {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "provider_id", nullable = false)
    private UUID providerId;
    @Column(name = "location_id", nullable = false)
    private UUID locationId;
    @Column(nullable = false)
    private boolean available;
    @Column(name = "travel_distance_km")
    private Integer travelDistanceKm;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProviderAreaAvailability() {}
    public ProviderAreaAvailability(UUID providerId, UUID locationId, boolean available) {
        this.providerId = providerId;
        this.locationId = locationId;
        this.available = available;
    }
    public ProviderAreaAvailability(UUID id, UUID providerId, UUID locationId, boolean available, Instant updatedAt) {
        this(providerId, locationId, available);
        this.id = id;
        this.updatedAt = updatedAt;
    }
    public void setAvailable(boolean available) { this.available = available; }
    public void setTravelDistanceKm(Integer travelDistanceKm) { this.travelDistanceKm = travelDistanceKm; }
    @PrePersist @PreUpdate void touch() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getProviderId() { return providerId; }
    public UUID getLocationId() { return locationId; }
    public boolean isAvailable() { return available; }
    public Integer getTravelDistanceKm() { return travelDistanceKm; }
    public Instant getUpdatedAt() { return updatedAt; }
}
