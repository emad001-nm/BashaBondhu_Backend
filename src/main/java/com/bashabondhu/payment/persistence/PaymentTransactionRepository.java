package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentTransaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface PaymentTransactionRepository extends MongoRepository<PaymentTransaction, UUID>, PaymentTransactionRepositoryCustom {
    long countByStatus(PaymentStatus status);
    List<PaymentTransaction> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
    List<PaymentTransaction> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
