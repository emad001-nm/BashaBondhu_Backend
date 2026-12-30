package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.ProviderBookingDecline;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface ProviderBookingDeclineRepository extends MongoRepository<ProviderBookingDecline, UUID> {
    boolean existsByProviderIdAndBookingId(UUID providerId, UUID bookingId);
    List<ProviderBookingDecline> findByProviderId(UUID providerId);
}
