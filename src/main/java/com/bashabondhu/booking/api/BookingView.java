package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BookingView(UUID id, String bookingReference, UUID customerId, String customerName,
        String customerEmail, UUID providerId, String providerName, String providerEmail, UUID serviceId,
        String serviceName, UUID locationId, String locationName, String serviceAddress, Instant scheduledAt,
        BigDecimal bookingValue, BookingStatus status, boolean delayed, String cancellationReason,
        String disputeSummary, Instant createdAt, Instant updatedAt) {}
