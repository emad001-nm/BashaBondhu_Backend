package com.bashabondhu.catalog.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Document(collection = "service_pricing_versions")
@CompoundIndex(name = "uk_service_pricing_effective", def = "{'service_id': 1, 'effective_from': 1}", unique = true)
public class ServicePricingVersion {
    @Id
    private UUID id;
    @Field("service_id")
    private UUID serviceId;
    @Field("effective_from")
    private LocalDate effectiveFrom;
    @Field("default_price")
    private BigDecimal defaultPrice;
    @Field("minimum_price")
    private BigDecimal minimumPrice;
    @Field("starting_price")
    private BigDecimal startingPrice;
    @Field("inspection_fee")
    private BigDecimal inspectionFee;
    @Field("additional_charges")
    private List<PricingAdditionalCharge> additionalCharges = new ArrayList<>();
    @Field("regional_adjustments")
    private List<PricingRegionalAdjustment> regionalAdjustments = new ArrayList<>();
    @Field("created_by")
    private UUID createdBy;
    private String reason;
    @Field("created_at")
    private Instant createdAt;

    protected ServicePricingVersion() {}

    public ServicePricingVersion(UUID serviceId, LocalDate effectiveFrom, BigDecimal defaultPrice,
            BigDecimal minimumPrice, BigDecimal startingPrice, BigDecimal inspectionFee,
            List<PricingAdditionalCharge> additionalCharges,
            List<PricingRegionalAdjustment> regionalAdjustments, UUID createdBy, String reason) {
        this.id = UUID.randomUUID();
        this.serviceId = serviceId;
        this.effectiveFrom = effectiveFrom;
        this.defaultPrice = defaultPrice;
        this.minimumPrice = minimumPrice;
        this.startingPrice = startingPrice;
        this.inspectionFee = inspectionFee;
        this.additionalCharges = new ArrayList<>(additionalCharges);
        this.regionalAdjustments = new ArrayList<>(regionalAdjustments);
        this.createdBy = createdBy;
        this.reason = reason;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getServiceId() { return serviceId; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public BigDecimal getDefaultPrice() { return defaultPrice; }
    public BigDecimal getMinimumPrice() { return minimumPrice; }
    public BigDecimal getStartingPrice() { return startingPrice; }
    public BigDecimal getInspectionFee() { return inspectionFee; }
    public List<PricingAdditionalCharge> getAdditionalCharges() { return List.copyOf(additionalCharges); }
    public List<PricingRegionalAdjustment> getRegionalAdjustments() { return List.copyOf(regionalAdjustments); }
    public UUID getCreatedBy() { return createdBy; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
