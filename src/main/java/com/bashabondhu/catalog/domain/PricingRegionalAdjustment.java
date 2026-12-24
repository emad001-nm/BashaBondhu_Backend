package com.bashabondhu.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.util.UUID;

@Embeddable
public class PricingRegionalAdjustment {
    @Column(name = "location_id", nullable = false)
    private UUID locationId;
    @Enumerated(EnumType.STRING)
    @Column(name = "adjustment_mode", nullable = false, length = 24)
    private PricingAdjustmentMode mode;
    @Column(name = "adjustment_value", nullable = false, precision = 8, scale = 2)
    private BigDecimal value;
    @Column(name = "adjustment_note", length = 500)
    private String note;

    protected PricingRegionalAdjustment() {}

    public PricingRegionalAdjustment(UUID locationId, PricingAdjustmentMode mode, BigDecimal value, String note) {
        this.locationId = locationId;
        this.mode = mode;
        this.value = value;
        this.note = note;
    }

    public UUID getLocationId() { return locationId; }
    public PricingAdjustmentMode getMode() { return mode; }
    public BigDecimal getValue() { return value; }
    public String getNote() { return note; }
}
