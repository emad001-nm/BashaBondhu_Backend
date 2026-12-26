package com.bashabondhu.quotation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quotations", indexes = {
        @Index(name = "ix_quotation_reference", columnList = "quotation_reference", unique = true),
        @Index(name = "ix_quotation_status_expiry", columnList = "status,valid_until"),
        @Index(name = "ix_quotation_service_created", columnList = "service_id,created_at"),
        @Index(name = "ix_quotation_booking", columnList = "booking_id,created_at"),
        @Index(name = "ix_quotation_provider", columnList = "provider_id,status")
})
public class Quotation {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "quotation_reference", nullable = false, unique = true, length = 32) private String reference;
    // Nullable only for compatibility with old admin-only quote rows. New quotes always require a booking.
    @Column(name = "booking_id") private UUID bookingId;
    @Column(name = "customer_id", nullable = false) private UUID customerId;
    @Column(name = "provider_id", nullable = false) private UUID providerId;
    @Column(name = "service_id", nullable = false) private UUID serviceId;
    @Column(name = "location_id") private UUID locationId;
    @Column(name = "labor_cost", precision = 12, scale = 2) private BigDecimal laborCost;
    @Column(name = "material_cost", precision = 12, scale = 2) private BigDecimal materialCost;
    @Column(name = "additional_charges", precision = 12, scale = 2) private BigDecimal additionalCharges;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(name = "work_description", length = 2000) private String workDescription;
    @Column(name = "estimated_duration_minutes") private int estimatedDurationMinutes;
    @Column(name = "terms_and_conditions", length = 3000) private String termsAndConditions;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private QuotationStatus status;
    @Column(name = "valid_until", nullable = false) private Instant validUntil;
    @Column(name = "submitted_at") private Instant submittedAt;
    @Column(name = "complaint_summary", length = 1000) private String complaintSummary;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Quotation() {}

    public Quotation(String reference, UUID bookingId, UUID customerId, UUID providerId, UUID serviceId,
            UUID locationId, BigDecimal laborCost, BigDecimal materialCost, BigDecimal additionalCharges,
            String workDescription, int estimatedDurationMinutes, String termsAndConditions) {
        this.reference = reference;
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.providerId = providerId;
        this.serviceId = serviceId;
        this.locationId = locationId;
        this.laborCost = laborCost;
        this.materialCost = materialCost;
        this.additionalCharges = additionalCharges;
        this.amount = laborCost.add(materialCost).add(additionalCharges);
        this.workDescription = workDescription;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
        this.termsAndConditions = termsAndConditions;
        this.status = QuotationStatus.DRAFT;
        // Keep the existing non-null column valid while the provider edits a draft; submit() resets this by policy.
        this.validUntil = Instant.now().plusSeconds(7 * 86400L);
    }

    public void submit(Instant validUntil) {
        if (status != QuotationStatus.DRAFT) throw new IllegalStateException("Only draft quotations can be submitted.");
        this.validUntil = validUntil;
        this.submittedAt = Instant.now();
        this.status = QuotationStatus.SUBMITTED;
    }

    public void editDraft(BigDecimal laborCost, BigDecimal materialCost, BigDecimal additionalCharges,
            String workDescription, int estimatedDurationMinutes, String termsAndConditions) {
        if (status != QuotationStatus.DRAFT) throw new IllegalStateException("Only a draft quotation can be edited.");
        this.laborCost = laborCost;
        this.materialCost = materialCost;
        this.additionalCharges = additionalCharges;
        this.amount = laborCost.add(materialCost).add(additionalCharges);
        this.workDescription = workDescription;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
        this.termsAndConditions = termsAndConditions;
    }

    public void changeStatus(QuotationStatus next) { this.status = next; }

    @PrePersist void create() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void update() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public String getReference() { return reference; }
    public UUID getBookingId() { return bookingId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; }
    public UUID getLocationId() { return locationId; }
    public BigDecimal getLaborCost() { return laborCost; }
    public BigDecimal getMaterialCost() { return materialCost; }
    public BigDecimal getAdditionalCharges() { return additionalCharges; }
    public BigDecimal getAmount() { return amount; }
    public String getWorkDescription() { return workDescription; }
    public int getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public String getTermsAndConditions() { return termsAndConditions; }
    public QuotationStatus getStatus() { return status; }
    public Instant getValidUntil() { return validUntil; }
    public Instant getSubmittedAt() { return submittedAt; }
    public String getComplaintSummary() { return complaintSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
