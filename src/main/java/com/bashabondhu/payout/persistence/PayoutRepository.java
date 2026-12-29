package com.bashabondhu.payout.persistence;

import com.bashabondhu.payout.domain.PayoutRequest;
import com.bashabondhu.payout.domain.PayoutStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PayoutRepository extends MongoRepository<PayoutRequest, UUID>, PayoutRepositoryCustom {
    long countByStatus(PayoutStatus status);
    List<PayoutRequest> findByProviderIdOrderByCreatedAtDesc(UUID providerId);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<PayoutRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
