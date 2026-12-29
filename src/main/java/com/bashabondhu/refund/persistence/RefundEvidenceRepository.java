package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundEvidence;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Collection;
import java.util.UUID;

public interface RefundEvidenceRepository extends MongoRepository<RefundEvidence, UUID> {
    List<RefundEvidence> findByRefundIdOrderByUploadedAtDesc(UUID refundId);
    List<RefundEvidence> findByRefundIdIn(Collection<UUID> refundIds);
}
