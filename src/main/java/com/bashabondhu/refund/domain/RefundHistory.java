package com.bashabondhu.refund.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "refund_history")
@CompoundIndex(name = "ix_refund_history_time", def = "{'refund_id': 1, 'occurred_at': -1}")
public class RefundHistory {
    @Id private UUID id;
    @Field("refund_id") private UUID refundId;
    @Field("previous_status") private RefundStatus previousStatus;
    @Field("new_status") private RefundStatus newStatus;
    private String reason;
    @Field("execution_reference") private String executionReference;
    @Field("changed_by") private UUID changedBy;
    @Field("occurred_at") private Instant occurredAt;

    protected RefundHistory() {}

    public RefundHistory(UUID refundId, RefundStatus previous, RefundStatus next,
                         String reason, String execution, UUID actor) {
        this.id = UUID.randomUUID();
        this.refundId = refundId;
        this.previousStatus = previous;
        this.newStatus = next;
        this.reason = reason;
        this.executionReference = execution;
        this.changedBy = actor;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getRefundId() { return refundId; }
    public RefundStatus getPreviousStatus() { return previousStatus; }
    public RefundStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public String getExecutionReference() { return executionReference; }
    public UUID getChangedBy() { return changedBy; }
    public Instant getOccurredAt() { return occurredAt; }
}
