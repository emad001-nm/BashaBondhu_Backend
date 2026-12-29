package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentCallbackReceipt;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PaymentCallbackReceiptRepository extends MongoRepository<PaymentCallbackReceipt, UUID> {
    long countByDuplicateDeliveryTrue();
    List<PaymentCallbackReceipt> findByPaymentIdOrderByReceivedAtDesc(UUID paymentId);
    List<PaymentCallbackReceipt> findByPaymentIdInAndDuplicateDeliveryTrue(Collection<UUID> paymentIds);
}
