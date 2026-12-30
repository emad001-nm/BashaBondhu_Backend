package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeKind;
import com.bashabondhu.dispute.domain.DisputeStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DisputeCaseRepository extends MongoRepository<DisputeCase, UUID>, DisputeCaseRepositoryCustom {
    long countByStatus(DisputeStatus status);
    List<DisputeCase> findTop100ByKindOrderByCreatedAtDesc(DisputeKind kind);
    List<DisputeCase> findTop100ByKindOrderByUpdatedAtDesc(DisputeKind kind);
    List<DisputeCase> findByProviderId(UUID providerId);
    List<DisputeCase> findByProviderIdOrderByCreatedAtDesc(UUID providerId);
    List<DisputeCase> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<DisputeCase> findByBookingIdIn(Collection<UUID> bookingIds);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<DisputeCase> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
