package com.bashabondhu.quotation.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "quotations")
@CompoundIndexes({
        @CompoundIndex(name = "ix_quotation_status_expiry", def = "{'status': 1, 'valid_until': 1}"),
        @CompoundIndex(name = "ix_quotation_service_created", def = "{'service_id': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_quotation_booking", def = "{'booking_id': 1, 'created_at': 1}"),
        @CompoundIndex(name = "ix_quotation_provider", def = "{'provider_id': 1, 'status': 1}"),
        @CompoundIndex(name = "ix_quotation_customer_created", def = "{'customer_id': 1, 'created_at': -1}")
})
public class Quotation {
    @Id private UUID id;
    @Field("quotation_reference") @Indexed(name = "ix_quotation_reference", unique = true) private String reference;
    @Field("booking_id") private UUID bookingId;
    @Field("customer_id") private UUID customerId;
    @Field("provider_id") private UUID providerId;
    @Field("service_id") private UUID serviceId;
    @Field("location_id") private UUID locationId;
    @Field("labor_cost") private BigDecimal laborCost;
    @Field("material_cost") private BigDecimal materialCost;
    @Field("additional_charges") private BigDecimal additionalCharges;
    private BigDecimal amount;
    @Field("work_description") private String workDescription;
    @Field("estimated_duration_minutes") private int estimatedDurationMinutes;
    @Field("terms_and_conditions") private String termsAndConditions;
    private QuotationStatus status;
    @Field("valid_until") private Instant validUntil;
    @Field("submitted_at") private Instant submittedAt;
    @Field("complaint_summary") private String complaintSummary;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected Quotation() {}

    public Quotation(String reference, UUID bookingId, UUID customerId, UUID providerId, UUID serviceId,
            UUID locationId, BigDecimal laborCost, BigDecimal materialCost, BigDecimal additionalCharges,
            String workDescription, int estimatedDurationMinutes, String termsAndConditions) {
        this.id = UUID.randomUUID();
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
        this.validUntil = Instant.now().plusSeconds(7 * 86400L);
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void submit(Instant validUntil) {
        if (status != QuotationStatus.DRAFT) throw new IllegalStateException("Only draft quotations can be submitted.");
        this.validUntil = validUntil;
        this.submittedAt = Instant.now();
        this.status = QuotationStatus.SUBMITTED;
        this.updatedAt = this.submittedAt;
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
        this.updatedAt = Instant.now();
    }

    public void changeStatus(QuotationStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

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
