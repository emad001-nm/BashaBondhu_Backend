package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DisputeCaseRepository extends MongoRepository<DisputeCase, UUID>, DisputeCaseRepositoryCustom {
    long countByStatus(DisputeStatus status);
    List<DisputeCase> findByProviderId(UUID providerId);
    List<DisputeCase> findByBookingIdIn(Collection<UUID> bookingIds);
}
