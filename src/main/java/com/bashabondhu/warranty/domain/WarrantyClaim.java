package com.bashabondhu.warranty.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "warranty_claims")
@CompoundIndexes({
        @CompoundIndex(name = "ix_warranty_claim_status_time", def = "{'status': 1, 'created_at': 1}"),
        @CompoundIndex(name = "uk_warranty_claim_booking_customer", def = "{'booking_id': 1, 'customer_id': 1}", unique = true)
})
public class WarrantyClaim {
    @Id private UUID id;
    @Field("claim_reference") @Indexed(unique = true) private String claimReference;
    @Field("booking_id") @Indexed(name = "ix_warranty_claim_booking") private UUID bookingId;
    @Field("customer_id") private UUID customerId;
    @Field("provider_id") private UUID providerId;
    @Field("service_id") private UUID serviceId;
    @Field("policy_duration_days") private int policyDurationDays;
    @Field("policy_terms_snapshot") private String policyTermsSnapshot;
    private String reason;
    private WarrantyClaimStatus status;
    @Field("decision_reason") private String decisionReason;
    @Field("reviewed_by") private UUID reviewedBy;
    @Field("reviewed_at") private Instant reviewedAt;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected WarrantyClaim() {}

    public WarrantyClaim(String reference, UUID bookingId, UUID customerId, UUID providerId, UUID serviceId,
                         String reason, int policyDurationDays, String policyTermsSnapshot) {
        this.id = UUID.randomUUID();
        this.claimReference = reference;
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.providerId = providerId;
        this.serviceId = serviceId;
        this.reason = reason.trim();
        this.policyDurationDays = policyDurationDays;
        this.policyTermsSnapshot = policyTermsSnapshot;
        this.status = WarrantyClaimStatus.SUBMITTED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void decide(WarrantyClaimStatus next, String reason, UUID actor) {
        if (next != WarrantyClaimStatus.APPROVED && next != WarrantyClaimStatus.REJECTED)
            throw new IllegalArgumentException("A warranty claim must be approved or rejected.");
        this.status = next;
        this.decisionReason = reason.trim();
        this.reviewedBy = actor;
        this.reviewedAt = Instant.now();
        this.updatedAt = this.reviewedAt;
    }

    public void startReview(String reason, UUID actor) {
        if (status != WarrantyClaimStatus.SUBMITTED)
            throw new IllegalStateException("Only submitted claims can enter review.");
        this.status = WarrantyClaimStatus.UNDER_REVIEW;
        this.decisionReason = reason.trim();
        this.reviewedBy = actor;
        this.reviewedAt = Instant.now();
        this.updatedAt = this.reviewedAt;
    }

    public UUID getId() { return id; }
    public String getClaimReference() { return claimReference; }
    public UUID getBookingId() { return bookingId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; }
    public String getReason() { return reason; }
    public int getPolicyDurationDays() { return policyDurationDays; }
    public String getPolicyTermsSnapshot() { return policyTermsSnapshot; }
    public WarrantyClaimStatus getStatus() { return status; }
    public String getDecisionReason() { return decisionReason; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
