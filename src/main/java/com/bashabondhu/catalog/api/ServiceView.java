package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.domain.PricingMethod;
import java.math.BigDecimal;
import java.util.UUID;

public record ServiceView(UUID id, String categorySlug, String name, String slug, String description,
                          PricingMethod pricingMethod, BigDecimal startingPrice, Integer estimatedMinutes) {}
