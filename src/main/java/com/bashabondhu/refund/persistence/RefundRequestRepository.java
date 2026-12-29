package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface RefundRequestRepository extends MongoRepository<RefundRequest, UUID>, RefundRequestRepositoryCustom {
    long countByStatus(RefundStatus status);
    List<RefundRequest> findAllByPaymentIdOrderByCreatedAtAsc(UUID paymentId);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<RefundRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
