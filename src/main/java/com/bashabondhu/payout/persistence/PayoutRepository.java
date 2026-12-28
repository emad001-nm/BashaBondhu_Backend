package com.bashabondhu.payout.persistence;

import com.bashabondhu.payout.domain.PayoutRequest;
import com.bashabondhu.payout.domain.PayoutStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface PayoutRepository extends MongoRepository<PayoutRequest, UUID>, PayoutRepositoryCustom {
    long countByStatus(PayoutStatus status);
    List<PayoutRequest> findByProviderIdOrderByCreatedAtDesc(UUID providerId);
}
