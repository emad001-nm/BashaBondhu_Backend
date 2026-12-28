package com.bashabondhu.dispute.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "dispute_history")
@CompoundIndex(name = "ix_dispute_history_case_time", def = "{'dispute_id': 1, 'occurred_at': -1}")
public class DisputeHistory {
    @Id private UUID id;
    @Field("dispute_id") private UUID disputeId;
    @Field("event_type") private String eventType;
    @Field("previous_value") private String previousValue;
    @Field("new_value") private String newValue;
    private String reason;
    @Field("actor_id") private UUID actorId;
    @Field("occurred_at") private Instant occurredAt;

    protected DisputeHistory() {}

    public DisputeHistory(UUID disputeId, String eventType, String previousValue,
                          String newValue, String reason, UUID actorId) {
        this.id = UUID.randomUUID();
        this.disputeId = disputeId;
        this.eventType = eventType;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.reason = reason;
        this.actorId = actorId;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getDisputeId() { return disputeId; }
    public String getEventType() { return eventType; }
    public String getPreviousValue() { return previousValue; }
    public String getNewValue() { return newValue; }
    public String getReason() { return reason; }
    public UUID getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
}
