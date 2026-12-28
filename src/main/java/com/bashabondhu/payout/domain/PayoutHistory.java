package com.bashabondhu.payout.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "payout_history")
@CompoundIndex(name = "ix_payout_history_request_time", def = "{'payout_id': 1, 'occurred_at': 1}")
public class PayoutHistory {
    @Id private UUID id;
    @Field("payout_id") private UUID payoutId;
    @Field("previous_status") private PayoutStatus previousStatus;
    @Field("new_status") private PayoutStatus newStatus;
    private String reason;
    @Field("transfer_reference") private String transferReference;
    @Field("changed_by") private UUID changedBy;
    @Field("occurred_at") private Instant occurredAt;

    protected PayoutHistory() {}

    public PayoutHistory(UUID payoutId, PayoutStatus previous, PayoutStatus next,
                         String reason, String transferReference, UUID actor) {
        this.id = UUID.randomUUID();
        this.payoutId = payoutId;
        this.previousStatus = previous;
        this.newStatus = next;
        this.reason = reason;
        this.transferReference = transferReference;
        this.changedBy = actor;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPayoutId() { return payoutId; }
    public PayoutStatus getPreviousStatus() { return previousStatus; }
    public PayoutStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public String getTransferReference() { return transferReference; }
    public UUID getChangedBy() { return changedBy; }
    public Instant getOccurredAt() { return occurredAt; }
}
