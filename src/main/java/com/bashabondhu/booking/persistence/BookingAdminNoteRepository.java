package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.BookingAdminNote;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface BookingAdminNoteRepository extends MongoRepository<BookingAdminNote, UUID> {
    List<BookingAdminNote> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
}
