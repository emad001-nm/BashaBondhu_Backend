package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.BookingStatusHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface BookingStatusHistoryRepository extends MongoRepository<BookingStatusHistory, UUID> {
    List<BookingStatusHistory> findByBookingIdOrderByOccurredAtDesc(UUID bookingId);
    List<BookingStatusHistory> findByBookingIdIn(Collection<UUID> bookingIds);
}
