package com.bashabondhu.dispute.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="dispute_cases", indexes={@Index(name="ix_dispute_status_created",columnList="status,created_at"),@Index(name="ix_dispute_booking",columnList="booking_id"),@Index(name="ix_dispute_handler",columnList="assigned_handler_id")})
public class DisputeCase {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="case_reference",nullable=false,unique=true,length=32) private String caseReference;
    @Enumerated(EnumType.STRING) @Column(name="case_kind",nullable=false,length=24) private DisputeKind kind;
    @Column(name="booking_id",nullable=false) private UUID bookingId;
    @Column(name="opened_by",nullable=false) private UUID openedBy;
    @Column(name="customer_id",nullable=false) private UUID customerId;
    @Column(name="provider_id") private UUID providerId;
    @Column(nullable=false,length=80) private String category;
    @Column(nullable=false,length=2000) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private DisputeStatus status;
    @Column(name="assigned_handler_id") private UUID assignedHandlerId;
    @Enumerated(EnumType.STRING) @Column(name="final_decision",length=24) private DisputeDecision finalDecision;
    @Column(name="decision_reason",length=1500) private String decisionReason;
    @Column(name="resolved_by") private UUID resolvedBy;
    @Column(name="resolved_at") private Instant resolvedAt;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    @Version private long version;
    protected DisputeCase() {}
    public DisputeCase(String reference,DisputeKind kind,UUID bookingId,UUID openedBy,UUID customerId,UUID providerId,String category,String description){if(reference==null||reference.isBlank()||kind==null||bookingId==null||openedBy==null||customerId==null||category==null||category.isBlank()||description==null||description.isBlank())throw new IllegalArgumentException("A dispute needs a booking, reporter, category and description.");this.caseReference=reference.trim();this.kind=kind;this.bookingId=bookingId;this.openedBy=openedBy;this.customerId=customerId;this.providerId=providerId;this.category=category.trim();this.description=description.trim();status=DisputeStatus.OPEN;}
    public void assign(UUID handler){assignedHandlerId=handler;}
    public void changeStatus(DisputeStatus next){status=next;}
    public void decide(DisputeDecision decision,String reason,UUID actor){if(status==DisputeStatus.RESOLVED||status==DisputeStatus.CLOSED)throw new IllegalStateException("This case is already final.");finalDecision=decision;decisionReason=reason.trim();resolvedBy=actor;resolvedAt=Instant.now();status=DisputeStatus.RESOLVED;}
    @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;} @PreUpdate void update(){updatedAt=Instant.now();}
    public UUID getId(){return id;}public String getCaseReference(){return caseReference;}public DisputeKind getKind(){return kind;}public UUID getBookingId(){return bookingId;}public UUID getOpenedBy(){return openedBy;}public UUID getCustomerId(){return customerId;}public UUID getProviderId(){return providerId;}public String getCategory(){return category;}public String getDescription(){return description;}public DisputeStatus getStatus(){return status;}public UUID getAssignedHandlerId(){return assignedHandlerId;}public DisputeDecision getFinalDecision(){return finalDecision;}public String getDecisionReason(){return decisionReason;}public UUID getResolvedBy(){return resolvedBy;}public Instant getResolvedAt(){return resolvedAt;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
