package com.bashabondhu.payout.persistence;
import com.bashabondhu.payout.domain.PayoutHistory;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface PayoutHistoryRepository extends JpaRepository<PayoutHistory,UUID>{List<PayoutHistory> findByPayoutIdOrderByOccurredAtDesc(UUID payoutId);}
