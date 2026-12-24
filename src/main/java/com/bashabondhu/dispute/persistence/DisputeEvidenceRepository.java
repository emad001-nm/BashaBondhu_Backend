package com.bashabondhu.dispute.persistence;
import com.bashabondhu.dispute.domain.DisputeEvidence;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface DisputeEvidenceRepository extends JpaRepository<DisputeEvidence,UUID>{List<DisputeEvidence> findByDisputeIdOrderByUploadedAtDesc(UUID disputeId);}
