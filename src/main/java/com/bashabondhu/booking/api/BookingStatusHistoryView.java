package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.BookingStatus;
import java.time.Instant;
import java.util.UUID;

public record BookingStatusHistoryView(UUID id, BookingStatus previousStatus, BookingStatus newStatus,
        String reason, UUID changedBy, String source, Instant occurredAt) {}
