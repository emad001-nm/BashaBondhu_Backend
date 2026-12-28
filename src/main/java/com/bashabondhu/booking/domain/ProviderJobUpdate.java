package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "provider_job_updates")
@CompoundIndex(name = "ix_provider_job_update_booking_time", def = "{'booking_id': 1, 'created_at': 1}")
public class ProviderJobUpdate {
    @Id
    private UUID id;
    @Field("booking_id")
    private UUID bookingId;
    @Field("provider_id")
    private UUID providerId;
    private ProviderJobUpdateType type;
    private ProviderJobUpdateStatus status;
    private String description;
    @Field("proposed_amount")
    private BigDecimal proposedAmount;
    @Field("decision_reason")
    private String decisionReason;
    @Field("decided_by")
    private UUID decidedBy;
    @Field("created_at")
    private Instant createdAt;
    @Field("decided_at")
    private Instant decidedAt;

    protected ProviderJobUpdate() {}

    public ProviderJobUpdate(UUID bookingId, UUID providerId, ProviderJobUpdateType type,
            ProviderJobUpdateStatus status, String description, BigDecimal proposedAmount) {
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.providerId = providerId;
        this.type = type;
        this.status = status;
        this.description = description;
        this.proposedAmount = proposedAmount;
        this.createdAt = Instant.now();
    }

    public void decide(UUID customerId, boolean approve, String reason) {
        this.status = approve ? ProviderJobUpdateStatus.APPROVED : ProviderJobUpdateStatus.REJECTED;
        this.decidedBy = customerId;
        this.decisionReason = reason;
        this.decidedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getProviderId() { return providerId; }
    public ProviderJobUpdateType getType() { return type; }
    public ProviderJobUpdateStatus getStatus() { return status; }
    public String getDescription() { return description; }
    public BigDecimal getProposedAmount() { return proposedAmount; }
    public String getDecisionReason() { return decisionReason; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
}
