package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface RefundRequestRepository extends MongoRepository<RefundRequest, UUID>, RefundRequestRepositoryCustom {
    long countByStatus(RefundStatus status);
    List<RefundRequest> findAllByPaymentIdOrderByCreatedAtAsc(UUID paymentId);
}
