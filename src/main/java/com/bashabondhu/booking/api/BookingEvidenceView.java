package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.BookingEvidenceStage;
import java.time.Instant;
import java.util.UUID;

public record BookingEvidenceView(UUID id,UUID bookingId,UUID uploadedBy,BookingEvidenceStage stage,String filename,String contentType,long sizeBytes,Instant uploadedAt) {}
