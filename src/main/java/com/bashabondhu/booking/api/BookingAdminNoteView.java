package com.bashabondhu.booking.api;

import java.time.Instant;
import java.util.UUID;

public record BookingAdminNoteView(UUID id, UUID authorId, String authorName, String note, Instant createdAt) {}
