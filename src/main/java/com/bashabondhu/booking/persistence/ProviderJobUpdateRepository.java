package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.ProviderJobUpdate;
import com.bashabondhu.booking.domain.ProviderJobUpdateStatus;
import com.bashabondhu.booking.domain.ProviderJobUpdateType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderJobUpdateRepository extends JpaRepository<ProviderJobUpdate, UUID> {
    List<ProviderJobUpdate> findByBookingIdOrderByCreatedAtAsc(UUID bookingId);
    Optional<ProviderJobUpdate> findByIdAndBookingId(UUID id, UUID bookingId);
    boolean existsByBookingIdAndProviderIdAndTypeAndStatus(UUID bookingId, UUID providerId,
            ProviderJobUpdateType type, ProviderJobUpdateStatus status);
}
