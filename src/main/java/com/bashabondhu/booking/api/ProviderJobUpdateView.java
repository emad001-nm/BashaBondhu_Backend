package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.ProviderJobUpdateStatus;
import com.bashabondhu.booking.domain.ProviderJobUpdateType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProviderJobUpdateView(UUID id, UUID bookingId, UUID providerId, ProviderJobUpdateType type,
        ProviderJobUpdateStatus status, String description, BigDecimal proposedAmount, String decisionReason,
        Instant createdAt, Instant decidedAt) {}
