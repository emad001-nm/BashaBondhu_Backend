package com.bashabondhu.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

@Embeddable
public class PricingAdditionalCharge {
    @Column(name = "charge_name", nullable = false, length = 80)
    private String name;
    @Column(name = "charge_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    protected PricingAdditionalCharge() {}

    public PricingAdditionalCharge(String name, BigDecimal amount) {
        this.name = name;
        this.amount = amount;
    }

    public String getName() { return name; }
    public BigDecimal getAmount() { return amount; }
}
