package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.BookingEvidence;
import com.bashabondhu.booking.domain.BookingEvidenceStage;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingEvidenceRepository extends JpaRepository<BookingEvidence,UUID> {
    List<BookingEvidence> findByBookingIdOrderByUploadedAtAsc(UUID bookingId);
    boolean existsByBookingIdAndStage(UUID bookingId, BookingEvidenceStage stage);
}
