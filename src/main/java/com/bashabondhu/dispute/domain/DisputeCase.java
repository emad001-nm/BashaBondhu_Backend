package com.bashabondhu.dispute.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "dispute_cases")
@CompoundIndexes({
        @CompoundIndex(name = "ix_dispute_status_created", def = "{'status': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_dispute_kind_created", def = "{'case_kind': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_dispute_kind_updated", def = "{'case_kind': 1, 'updated_at': -1}"),
        @CompoundIndex(name = "ix_dispute_provider_created", def = "{'provider_id': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_dispute_customer_created", def = "{'customer_id': 1, 'created_at': -1}")
})
public class DisputeCase {
    @Id private UUID id;
    @Field("case_reference") @Indexed(unique = true) private String caseReference;
    @Field("case_kind") private DisputeKind kind;
    @Field("booking_id") @Indexed(name = "ix_dispute_booking") private UUID bookingId;
    @Field("opened_by") private UUID openedBy;
    @Field("customer_id") private UUID customerId;
    @Field("provider_id") private UUID providerId;
    private String category;
    private String description;
    private DisputeStatus status;
    @Field("assigned_handler_id") @Indexed(name = "ix_dispute_handler") private UUID assignedHandlerId;
    @Field("final_decision") private DisputeDecision finalDecision;
    @Field("decision_reason") private String decisionReason;
    @Field("resolved_by") private UUID resolvedBy;
    @Field("resolved_at") private Instant resolvedAt;
    @Field("created_at") @Indexed(name = "ix_dispute_created") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected DisputeCase() {}

    public DisputeCase(String reference, DisputeKind kind, UUID bookingId, UUID openedBy,
                       UUID customerId, UUID providerId, String category, String description) {
        if (reference == null || reference.isBlank() || kind == null || bookingId == null || openedBy == null
                || customerId == null || category == null || category.isBlank()
                || description == null || description.isBlank())
            throw new IllegalArgumentException("A dispute needs a booking, reporter, category and description.");
        this.id = UUID.randomUUID();
        this.caseReference = reference.trim();
        this.kind = kind;
        this.bookingId = bookingId;
        this.openedBy = openedBy;
        this.customerId = customerId;
        this.providerId = providerId;
        this.category = category.trim();
        this.description = description.trim();
        this.status = DisputeStatus.OPEN;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void assign(UUID handler) {
        this.assignedHandlerId = handler;
        this.updatedAt = Instant.now();
    }

    public void changeStatus(DisputeStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    public void decide(DisputeDecision decision, String reason, UUID actor) {
        if (status == DisputeStatus.RESOLVED || status == DisputeStatus.CLOSED)
            throw new IllegalStateException("This case is already final.");
        this.finalDecision = decision;
        this.decisionReason = reason.trim();
        this.resolvedBy = actor;
        this.resolvedAt = Instant.now();
        this.status = DisputeStatus.RESOLVED;
        this.updatedAt = this.resolvedAt;
    }

    public UUID getId() { return id; }
    public String getCaseReference() { return caseReference; }
    public DisputeKind getKind() { return kind; }
    public UUID getBookingId() { return bookingId; }
    public UUID getOpenedBy() { return openedBy; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProviderId() { return providerId; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public DisputeStatus getStatus() { return status; }
    public UUID getAssignedHandlerId() { return assignedHandlerId; }
    public DisputeDecision getFinalDecision() { return finalDecision; }
    public String getDecisionReason() { return decisionReason; }
    public UUID getResolvedBy() { return resolvedBy; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
