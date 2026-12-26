package com.bashabondhu.provider.api;

import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProviderCapabilityView(UUID id, UUID providerId, UUID serviceId, String serviceName,
        String categorySlug, int experienceYears, BigDecimal proposedPrice, boolean enabled,
        ProviderCapabilityStatus status, String decisionReason, Instant updatedAt) {}
