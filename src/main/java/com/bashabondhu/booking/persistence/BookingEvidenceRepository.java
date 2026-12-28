package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.BookingEvidence;
import com.bashabondhu.booking.domain.BookingEvidenceStage;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface BookingEvidenceRepository extends MongoRepository<BookingEvidence, UUID> {
    List<BookingEvidence> findByBookingIdOrderByUploadedAtAsc(UUID bookingId);
    boolean existsByBookingIdAndStage(UUID bookingId, BookingEvidenceStage stage);
}
