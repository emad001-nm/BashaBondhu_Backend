package com.bashabondhu.support.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "support_ticket_history")
@CompoundIndex(name = "ix_support_history_ticket_time", def = "{'ticket_id': 1, 'occurred_at': -1}")
public class SupportTicketHistory {
    @Id private UUID id;
    @Field("ticket_id") private UUID ticketId;
    @Field("action_type") private String actionType;
    @Field("previous_value") private String previousValue;
    @Field("new_value") private String newValue;
    private String reason;
    @Field("actor_id") private UUID actorId;
    @Field("occurred_at") private Instant occurredAt;

    protected SupportTicketHistory() {}

    public SupportTicketHistory(UUID ticketId, String action, String previous, String next, String reason, UUID actor) {
        this.id = UUID.randomUUID();
        this.ticketId = ticketId;
        this.actionType = action;
        this.previousValue = previous;
        this.newValue = next;
        this.reason = reason;
        this.actorId = actor;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTicketId() { return ticketId; }
    public String getActionType() { return actionType; }
    public String getPreviousValue() { return previousValue; }
    public String getNewValue() { return newValue; }
    public String getReason() { return reason; }
    public UUID getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
}
