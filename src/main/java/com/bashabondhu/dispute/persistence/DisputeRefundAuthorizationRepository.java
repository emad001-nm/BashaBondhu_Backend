package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeRefundAuthorization;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.UUID;

public interface DisputeRefundAuthorizationRepository extends MongoRepository<DisputeRefundAuthorization, UUID> {
    Optional<DisputeRefundAuthorization> findByDisputeId(UUID disputeId);
}
