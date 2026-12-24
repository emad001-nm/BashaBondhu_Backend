package com.bashabondhu.warranty.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="warranty_claims",indexes={@Index(name="ix_warranty_claim_status_time",columnList="status,created_at"),@Index(name="ix_warranty_claim_booking",columnList="booking_id")},uniqueConstraints=@UniqueConstraint(name="uk_warranty_claim_booking_customer",columnNames={"booking_id","customer_id"}))
public class WarrantyClaim{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="claim_reference",nullable=false,unique=true,length=32)private String claimReference;
 @Column(name="booking_id",nullable=false)private UUID bookingId;
 @Column(name="customer_id",nullable=false)private UUID customerId;
 @Column(name="provider_id")private UUID providerId;
 @Column(name="service_id",nullable=false)private UUID serviceId;
 @Column(name="policy_duration_days",nullable=false)private int policyDurationDays;
 @Column(name="policy_terms_snapshot",nullable=false,length=3000)private String policyTermsSnapshot;
 @Column(nullable=false,length=2000)private String reason;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=24)private WarrantyClaimStatus status;
 @Column(name="decision_reason",length=1500)private String decisionReason;
 @Column(name="reviewed_by")private UUID reviewedBy;
 @Column(name="reviewed_at")private Instant reviewedAt;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected WarrantyClaim(){}
 public WarrantyClaim(String reference,UUID bookingId,UUID customerId,UUID providerId,UUID serviceId,String reason,int policyDurationDays,String policyTermsSnapshot){claimReference=reference;this.bookingId=bookingId;this.customerId=customerId;this.providerId=providerId;this.serviceId=serviceId;this.reason=reason.trim();this.policyDurationDays=policyDurationDays;this.policyTermsSnapshot=policyTermsSnapshot;status=WarrantyClaimStatus.SUBMITTED;}
 public void decide(WarrantyClaimStatus next,String reason,UUID actor){if(next!=WarrantyClaimStatus.APPROVED&&next!=WarrantyClaimStatus.REJECTED)throw new IllegalArgumentException("A warranty claim must be approved or rejected.");status=next;decisionReason=reason.trim();reviewedBy=actor;reviewedAt=Instant.now();updatedAt=reviewedAt;}
 public void startReview(String reason,UUID actor){if(status!=WarrantyClaimStatus.SUBMITTED)throw new IllegalStateException("Only submitted claims can enter review.");status=WarrantyClaimStatus.UNDER_REVIEW;decisionReason=reason.trim();reviewedBy=actor;reviewedAt=Instant.now();updatedAt=reviewedAt;}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public String getClaimReference(){return claimReference;}public UUID getBookingId(){return bookingId;}public UUID getCustomerId(){return customerId;}public UUID getProviderId(){return providerId;}public UUID getServiceId(){return serviceId;}public String getReason(){return reason;}public int getPolicyDurationDays(){return policyDurationDays;}public String getPolicyTermsSnapshot(){return policyTermsSnapshot;}public WarrantyClaimStatus getStatus(){return status;}public String getDecisionReason(){return decisionReason;}public UUID getReviewedBy(){return reviewedBy;}public Instant getReviewedAt(){return reviewedAt;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
