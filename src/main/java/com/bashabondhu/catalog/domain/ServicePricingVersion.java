package com.bashabondhu.catalog.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "service_pricing_versions",
        uniqueConstraints = @UniqueConstraint(name = "uk_service_pricing_effective", columnNames = {"service_id", "effective_from"}),
        indexes = @Index(name = "ix_service_pricing_service_date", columnList = "service_id, effective_from"))
public class ServicePricingVersion {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "service_id", nullable = false)
    private UUID serviceId;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
    @Column(name = "default_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal defaultPrice;
    @Column(name = "minimum_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal minimumPrice;
    @Column(name = "starting_price", precision = 12, scale = 2)
    private BigDecimal startingPrice;
    @Column(name = "inspection_fee", precision = 12, scale = 2)
    private BigDecimal inspectionFee;
    @ElementCollection
    @CollectionTable(name = "service_pricing_additional_charges", joinColumns = @JoinColumn(name = "pricing_version_id"))
    @OrderColumn(name = "charge_order")
    private List<PricingAdditionalCharge> additionalCharges = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "service_pricing_regional_adjustments", joinColumns = @JoinColumn(name = "pricing_version_id"))
    @OrderColumn(name = "adjustment_order")
    private List<PricingRegionalAdjustment> regionalAdjustments = new ArrayList<>();
    @Column(name = "created_by", nullable = false)
    private UUID createdBy;
    @Column(nullable = false, length = 500)
    private String reason;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ServicePricingVersion() {}

    public ServicePricingVersion(UUID serviceId, LocalDate effectiveFrom, BigDecimal defaultPrice,
            BigDecimal minimumPrice, BigDecimal startingPrice, BigDecimal inspectionFee,
            List<PricingAdditionalCharge> additionalCharges,
            List<PricingRegionalAdjustment> regionalAdjustments, UUID createdBy, String reason) {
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
    }

    @jakarta.persistence.PrePersist void onCreate() { createdAt = Instant.now(); }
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
