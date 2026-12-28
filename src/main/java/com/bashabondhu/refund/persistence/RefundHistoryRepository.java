package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface RefundHistoryRepository extends MongoRepository<RefundHistory, UUID> {
    List<RefundHistory> findByRefundIdOrderByOccurredAtDesc(UUID refundId);
}
