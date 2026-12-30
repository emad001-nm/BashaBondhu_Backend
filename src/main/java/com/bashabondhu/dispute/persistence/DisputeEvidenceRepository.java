package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeEvidence;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DisputeEvidenceRepository extends MongoRepository<DisputeEvidence, UUID> {
    List<DisputeEvidence> findByDisputeIdOrderByUploadedAtDesc(UUID disputeId);
    List<DisputeEvidence> findByDisputeIdIn(Collection<UUID> disputeIds);
}
