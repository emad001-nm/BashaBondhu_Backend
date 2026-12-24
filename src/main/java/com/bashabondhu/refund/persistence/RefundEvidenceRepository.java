package com.bashabondhu.refund.persistence;
import com.bashabondhu.refund.domain.RefundEvidence;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface RefundEvidenceRepository extends JpaRepository<RefundEvidence,UUID>{List<RefundEvidence> findByRefundIdOrderByUploadedAtDesc(UUID refundId);}
