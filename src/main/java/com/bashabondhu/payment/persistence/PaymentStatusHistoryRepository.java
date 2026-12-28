package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentStatusHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface PaymentStatusHistoryRepository extends MongoRepository<PaymentStatusHistory, UUID> {
    List<PaymentStatusHistory> findByPaymentIdOrderByOccurredAtDesc(UUID paymentId);
}
