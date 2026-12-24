package com.bashabondhu.dispute.persistence;
import com.bashabondhu.dispute.domain.DisputeRefundAuthorization;import java.util.Optional;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface DisputeRefundAuthorizationRepository extends JpaRepository<DisputeRefundAuthorization,UUID>{Optional<DisputeRefundAuthorization> findByDisputeId(UUID disputeId);}
