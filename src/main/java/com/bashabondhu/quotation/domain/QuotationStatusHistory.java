package com.bashabondhu.quotation.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "quotation_status_history")
@CompoundIndex(name = "ix_quotation_history_time", def = "{'quotation_id': 1, 'occurred_at': -1}")
public class QuotationStatusHistory {
    @Id private UUID id;
    @Field("quotation_id") private UUID quotationId;
    @Field("previous_status") private QuotationStatus previousStatus;
    @Field("new_status") private QuotationStatus newStatus;
    private String reason;
    @Field("changed_by") private UUID changedBy;
    @Field("occurred_at") private Instant occurredAt;

    protected QuotationStatusHistory() {}

    public QuotationStatusHistory(UUID quotationId, QuotationStatus previous, QuotationStatus next, String reason, UUID actor) {
        this.id = UUID.randomUUID();
        this.quotationId = quotationId;
        this.previousStatus = previous;
        this.newStatus = next;
        this.reason = reason;
        this.changedBy = actor;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getQuotationId() { return quotationId; }
    public QuotationStatus getPreviousStatus() { return previousStatus; }
    public QuotationStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getChangedBy() { return changedBy; }
    public Instant getOccurredAt() { return occurredAt; }
}
