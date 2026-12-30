package com.bashabondhu.support.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "support_tickets")
@CompoundIndexes({
        @CompoundIndex(name = "ix_support_ticket_status_created", def = "{'status': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_support_ticket_assignee_status", def = "{'assigned_agent_id': 1, 'status': 1}"),
        @CompoundIndex(name = "ix_support_ticket_assignee_created", def = "{'assigned_agent_id': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_support_ticket_requester_created", def = "{'requester_id': 1, 'created_at': -1}")
})
public class SupportTicket {
    @Id private UUID id;
    @Field("ticket_reference") @Indexed(name = "uk_support_ticket_reference", unique = true) private String ticketReference;
    @Field("requester_id") private UUID requesterId;
    @Field("booking_id") private UUID bookingId;
    @Field("category_id") @Indexed(name = "ix_support_ticket_category") private UUID categoryId;
    @Field("priority_id") private UUID priorityId;
    private String subject;
    private String description;
    private SupportTicketStatus status;
    @Field("assigned_agent_id") private UUID assignedAgentId;
    private boolean escalated;
    @Field("escalation_reason") private String escalationReason;
    @Field("escalated_at") private Instant escalatedAt;
    @Field("first_response_at") private Instant firstResponseAt;
    @Field("resolved_at") private Instant resolvedAt;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected SupportTicket() {}

    public SupportTicket(String reference, UUID requester, UUID category, UUID priority, String subject, String description) {
        this(reference, requester, null, category, priority, subject, description);
    }

    public SupportTicket(String reference, UUID requester, UUID booking, UUID category, UUID priority,
                         String subject, String description) {
        this.id = UUID.randomUUID();
        this.ticketReference = reference;
        this.requesterId = requester;
        this.bookingId = booking;
        this.categoryId = category;
        this.priorityId = priority;
        this.subject = subject.trim();
        this.description = description.trim();
        this.status = SupportTicketStatus.OPEN;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void assign(UUID agent) {
        this.assignedAgentId = agent;
        this.updatedAt = Instant.now();
    }

    public void changeStatus(SupportTicketStatus next) {
        this.status = next;
        Instant now = Instant.now();
        if (next == SupportTicketStatus.IN_PROGRESS && firstResponseAt == null) firstResponseAt = now;
        if (next == SupportTicketStatus.RESOLVED || next == SupportTicketStatus.CLOSED) resolvedAt = now;
        else resolvedAt = null;
        this.updatedAt = now;
    }

    public void recordAgentResponse() {
        if (firstResponseAt == null) firstResponseAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void escalate(String reason) {
        if (status == SupportTicketStatus.RESOLVED || status == SupportTicketStatus.CLOSED)
            throw new IllegalStateException("Resolved tickets cannot be escalated.");
        this.escalated = true;
        this.escalationReason = reason.trim();
        this.escalatedAt = Instant.now();
        this.updatedAt = this.escalatedAt;
    }

    public UUID getId() { return id; }
    public String getTicketReference() { return ticketReference; }
    public UUID getRequesterId() { return requesterId; }
    public UUID getBookingId() { return bookingId; }
    public UUID getCategoryId() { return categoryId; }
    public UUID getPriorityId() { return priorityId; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public SupportTicketStatus getStatus() { return status; }
    public UUID getAssignedAgentId() { return assignedAgentId; }
    public boolean isEscalated() { return escalated; }
    public String getEscalationReason() { return escalationReason; }
    public Instant getEscalatedAt() { return escalatedAt; }
    public Instant getFirstResponseAt() { return firstResponseAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
