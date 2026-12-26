package com.bashabondhu.booking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "provider_job_updates", indexes = {
        @Index(name = "ix_provider_job_update_booking_time", columnList = "booking_id, created_at")
})
public class ProviderJobUpdate {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Column(name = "provider_id", nullable = false)
    private UUID providerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private ProviderJobUpdateType type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32)
    private ProviderJobUpdateStatus status;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(precision = 12, scale = 2)
    private BigDecimal proposedAmount;
    @Column(length = 500)
    private String decisionReason;
    @Column(name = "decided_by")
    private UUID decidedBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "decided_at")
    private Instant decidedAt;

    protected ProviderJobUpdate() {}

    public ProviderJobUpdate(UUID bookingId, UUID providerId, ProviderJobUpdateType type,
            ProviderJobUpdateStatus status, String description, BigDecimal proposedAmount) {
        this.bookingId = bookingId;
        this.providerId = providerId;
        this.type = type;
        this.status = status;
        this.description = description;
        this.proposedAmount = proposedAmount;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }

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
