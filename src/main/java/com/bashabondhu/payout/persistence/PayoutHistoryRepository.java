package com.bashabondhu.payout.persistence;

import com.bashabondhu.payout.domain.PayoutHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface PayoutHistoryRepository extends MongoRepository<PayoutHistory, UUID> {
    List<PayoutHistory> findByPayoutIdOrderByOccurredAtDesc(UUID payoutId);
}
