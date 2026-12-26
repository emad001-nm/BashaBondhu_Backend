package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentStatusHistoryRepository extends JpaRepository<PaymentStatusHistory, UUID> {
    List<PaymentStatusHistory> findByPaymentIdOrderByOccurredAtDesc(UUID paymentId);
}
