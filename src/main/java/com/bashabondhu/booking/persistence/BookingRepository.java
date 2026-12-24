package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import java.util.UUID;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BookingRepository extends JpaRepository<Booking, UUID>, JpaSpecificationExecutor<Booking> {
    long countByStatus(BookingStatus status);
    long countByStatusIn(Collection<BookingStatus> statuses);
    List<Booking> findByCustomerIdOrderByScheduledAtDesc(UUID customerId);
    List<Booking> findByProviderIdOrderByScheduledAtDesc(UUID providerId);
    List<Booking> findByStatusOrderByScheduledAtAsc(BookingStatus status);
    List<Booking> findByProviderIdAndStatusInAndScheduledAtBetween(UUID providerId, Collection<BookingStatus> statuses,
            Instant from, Instant to);
}
