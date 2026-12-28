package com.bashabondhu.quotation.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "quotation_policies")
public class QuotationPolicy {
    @Id private Integer id;
    @Field("validity_days") private int validityDays;
    @Field("suspicious_deviation_percent") private int suspiciousDeviationPercent;
    @Field("require_price_breakdown") private boolean requirePriceBreakdown;
    @Field("updated_by") private UUID updatedBy;
    @Field("updated_at") private Instant updatedAt;

    protected QuotationPolicy() {}

    public QuotationPolicy(int validityDays, int suspiciousDeviationPercent, boolean requirePriceBreakdown, UUID actor) {
        this.id = 1;
        this.validityDays = validityDays;
        this.suspiciousDeviationPercent = suspiciousDeviationPercent;
        this.requirePriceBreakdown = requirePriceBreakdown;
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }

    public void update(int days, int deviation, boolean breakdown, UUID actor) {
        this.validityDays = days;
        this.suspiciousDeviationPercent = deviation;
        this.requirePriceBreakdown = breakdown;
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }

    public Integer getId() { return id; }
    public int getValidityDays() { return validityDays; }
    public int getSuspiciousDeviationPercent() { return suspiciousDeviationPercent; }
    public boolean isRequirePriceBreakdown() { return requirePriceBreakdown; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
