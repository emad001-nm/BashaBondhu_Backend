package com.bashabondhu.refund.persistence;
import com.bashabondhu.refund.domain.RefundHistory;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface RefundHistoryRepository extends JpaRepository<RefundHistory,UUID>{List<RefundHistory> findByRefundIdOrderByOccurredAtDesc(UUID refundId);}
