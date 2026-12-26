package com.bashabondhu.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_status_history", indexes = @Index(name = "ix_payment_history_time", columnList = "payment_id,occurred_at"))
public class PaymentStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "payment_id", nullable = false) private UUID paymentId;
    @Enumerated(EnumType.STRING) @Column(name = "previous_status", length = 24) private PaymentStatus previousStatus;
    @Enumerated(EnumType.STRING) @Column(name = "new_status", nullable = false, length = 24) private PaymentStatus newStatus;
    @Column(nullable = false, length = 500) private String reason;
    @Column(name = "actor_id", nullable = false) private UUID actorId;
    @Column(name = "occurred_at", nullable = false, updatable = false) private Instant occurredAt;

    protected PaymentStatusHistory() {}
    public PaymentStatusHistory(UUID paymentId, PaymentStatus previous, PaymentStatus next, String reason, UUID actorId) {
        this.paymentId = paymentId; this.previousStatus = previous; this.newStatus = next;
        this.reason = reason; this.actorId = actorId; this.occurredAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public PaymentStatus getPreviousStatus() { return previousStatus; }
    public PaymentStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
}
