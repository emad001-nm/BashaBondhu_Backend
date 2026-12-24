package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.domain.PricingMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ManagedServiceView(UUID id, String categorySlug, String name, String slug, String description,
        PricingMethod pricingMethod, BigDecimal startingPrice, Integer estimatedMinutes,
        List<String> includedTasks, List<String> excludedTasks, List<String> requirements,
        boolean warrantyEligible, Integer warrantyDurationDays, String warrantyTerms,
        boolean active, Instant createdAt, Instant updatedAt) {}
