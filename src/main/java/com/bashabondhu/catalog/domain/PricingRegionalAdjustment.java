package com.bashabondhu.catalog.domain;

import java.math.BigDecimal;
import java.util.UUID;

public class PricingRegionalAdjustment {
    private UUID locationId;
    private PricingAdjustmentMode mode;
    private BigDecimal value;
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
