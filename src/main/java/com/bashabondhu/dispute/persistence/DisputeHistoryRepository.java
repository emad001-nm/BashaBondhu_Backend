package com.bashabondhu.dispute.persistence;
import com.bashabondhu.dispute.domain.DisputeHistory;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface DisputeHistoryRepository extends JpaRepository<DisputeHistory,UUID>{List<DisputeHistory> findByDisputeIdOrderByOccurredAtDesc(UUID disputeId);}
