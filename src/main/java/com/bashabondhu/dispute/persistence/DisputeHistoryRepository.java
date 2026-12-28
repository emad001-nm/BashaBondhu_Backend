package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface DisputeHistoryRepository extends MongoRepository<DisputeHistory, UUID> {
    List<DisputeHistory> findByDisputeIdOrderByOccurredAtDesc(UUID disputeId);
}
