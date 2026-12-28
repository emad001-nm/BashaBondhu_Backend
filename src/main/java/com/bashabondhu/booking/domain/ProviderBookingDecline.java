package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "provider_booking_declines")
@CompoundIndex(name = "uk_provider_booking_decline", def = "{'provider_id': 1, 'booking_id': 1}", unique = true)
public class ProviderBookingDecline {
    @Id
    private UUID id;
    @Field("provider_id")
    private UUID providerId;
    @Field("booking_id")
    private UUID bookingId;
    private String reason;
    @Field("created_at")
    private Instant createdAt;

    protected ProviderBookingDecline() {}
    public ProviderBookingDecline(UUID providerId, UUID bookingId, String reason) {
        this.id = UUID.randomUUID();
        this.providerId = providerId;
        this.bookingId = bookingId;
        this.reason = reason;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getProviderId() { return providerId; }
    public UUID getBookingId() { return bookingId; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
