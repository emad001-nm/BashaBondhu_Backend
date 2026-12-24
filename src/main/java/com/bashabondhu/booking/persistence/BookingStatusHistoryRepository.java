package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.BookingStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingStatusHistoryRepository extends JpaRepository<BookingStatusHistory, UUID> {
    List<BookingStatusHistory> findByBookingIdOrderByOccurredAtDesc(UUID bookingId);
}
