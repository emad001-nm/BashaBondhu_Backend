package com.bashabondhu.catalog.domain;

import java.math.BigDecimal;

public class PricingAdditionalCharge {
    private String name;
    private BigDecimal amount;

    protected PricingAdditionalCharge() {}

    public PricingAdditionalCharge(String name, BigDecimal amount) {
        this.name = name;
        this.amount = amount;
    }

    public String getName() { return name; }
    public BigDecimal getAmount() { return amount; }
}
