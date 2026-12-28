package com.bashabondhu.servicearea.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "provider_area_availability")
@CompoundIndexes({
        @CompoundIndex(name = "uk_provider_area_availability_provider_location", def = "{'provider_id': 1, 'location_id': 1}", unique = true),
        @CompoundIndex(name = "ix_paa_provider_available", def = "{'provider_id': 1, 'available': 1, 'location_id': 1}"),
        @CompoundIndex(name = "ix_paa_location_available", def = "{'location_id': 1, 'available': 1, 'provider_id': 1}")
})
public class ProviderAreaAvailability {
    @Id
    private UUID id;
    @Field("provider_id")
    private UUID providerId;
    @Field("location_id")
    private UUID locationId;
    private boolean available;
    @Field("travel_distance_km")
    private Integer travelDistanceKm;
    @Field("updated_at")
    private Instant updatedAt;

    protected ProviderAreaAvailability() {}

    public ProviderAreaAvailability(UUID providerId, UUID locationId, boolean available) {
        this.id = UUID.randomUUID();
        this.providerId = providerId;
        this.locationId = locationId;
        this.available = available;
        this.updatedAt = Instant.now();
    }

    public ProviderAreaAvailability(UUID id, UUID providerId, UUID locationId, boolean available, Instant updatedAt) {
        this(providerId, locationId, available);
        this.id = id;
        this.updatedAt = updatedAt;
    }

    public void setAvailable(boolean available) {
        this.available = available;
        this.updatedAt = Instant.now();
    }

    public void setTravelDistanceKm(Integer travelDistanceKm) {
        this.travelDistanceKm = travelDistanceKm;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getProviderId() { return providerId; }
    public UUID getLocationId() { return locationId; }
    public boolean isAvailable() { return available; }
    public Integer getTravelDistanceKm() { return travelDistanceKm; }
    public Instant getUpdatedAt() { return updatedAt; }
}
