package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.BookingAdminNote;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingAdminNoteRepository extends JpaRepository<BookingAdminNote, UUID> {
    List<BookingAdminNote> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
}
