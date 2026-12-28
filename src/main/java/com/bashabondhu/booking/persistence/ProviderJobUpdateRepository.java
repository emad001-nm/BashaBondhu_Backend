package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.ProviderJobUpdate;
import com.bashabondhu.booking.domain.ProviderJobUpdateStatus;
import com.bashabondhu.booking.domain.ProviderJobUpdateType;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderJobUpdateRepository extends MongoRepository<ProviderJobUpdate, UUID> {
    List<ProviderJobUpdate> findByBookingIdOrderByCreatedAtAsc(UUID bookingId);
    Optional<ProviderJobUpdate> findByIdAndBookingId(UUID id, UUID bookingId);
    boolean existsByBookingIdAndProviderIdAndTypeAndStatus(UUID bookingId, UUID providerId,
            ProviderJobUpdateType type, ProviderJobUpdateStatus status);
}
