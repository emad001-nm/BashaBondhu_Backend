package com.bashabondhu.payment.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "payment_status_history")
@CompoundIndex(name = "ix_payment_history_time", def = "{'payment_id': 1, 'occurred_at': -1}")
public class PaymentStatusHistory {
    @Id private UUID id;
    @Field("payment_id") private UUID paymentId;
    @Field("previous_status") private PaymentStatus previousStatus;
    @Field("new_status") private PaymentStatus newStatus;
    private String reason;
    @Field("actor_id") private UUID actorId;
    @Field("occurred_at") private Instant occurredAt;

    protected PaymentStatusHistory() {}

    public PaymentStatusHistory(UUID paymentId, PaymentStatus previous, PaymentStatus next, String reason, UUID actorId) {
        this.id = UUID.randomUUID();
        this.paymentId = paymentId;
        this.previousStatus = previous;
        this.newStatus = next;
        this.reason = reason;
        this.actorId = actorId;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public PaymentStatus getPreviousStatus() { return previousStatus; }
    public PaymentStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
}
