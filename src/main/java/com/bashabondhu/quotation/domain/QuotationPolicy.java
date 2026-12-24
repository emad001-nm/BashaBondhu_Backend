package com.bashabondhu.quotation.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="quotation_policies")
public class QuotationPolicy {
    @Id private Integer id;
    @Column(name="validity_days",nullable=false) private int validityDays;
    @Column(name="suspicious_deviation_percent",nullable=false) private int suspiciousDeviationPercent;
    @Column(name="require_price_breakdown",nullable=false) private boolean requirePriceBreakdown;
    @Column(name="updated_by",nullable=false) private UUID updatedBy;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected QuotationPolicy(){}
    public QuotationPolicy(int validityDays,int suspiciousDeviationPercent,boolean requirePriceBreakdown,UUID actor){id=1;this.validityDays=validityDays;this.suspiciousDeviationPercent=suspiciousDeviationPercent;this.requirePriceBreakdown=requirePriceBreakdown;updatedBy=actor;updatedAt=Instant.now();}
    public void update(int days,int deviation,boolean breakdown,UUID actor){validityDays=days;suspiciousDeviationPercent=deviation;requirePriceBreakdown=breakdown;updatedBy=actor;updatedAt=Instant.now();}
    public int getValidityDays(){return validityDays;} public int getSuspiciousDeviationPercent(){return suspiciousDeviationPercent;} public boolean isRequirePriceBreakdown(){return requirePriceBreakdown;} public UUID getUpdatedBy(){return updatedBy;} public Instant getUpdatedAt(){return updatedAt;}
}
