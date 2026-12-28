package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentReconciliation;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface PaymentReconciliationRepository extends MongoRepository<PaymentReconciliation, UUID> {
    List<PaymentReconciliation> findByPaymentIdOrderByReconciledAtDesc(UUID paymentId);
}
