package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.ProviderBookingDecline;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderBookingDeclineRepository extends JpaRepository<ProviderBookingDecline,UUID> {
    boolean existsByProviderIdAndBookingId(UUID providerId,UUID bookingId);
}
