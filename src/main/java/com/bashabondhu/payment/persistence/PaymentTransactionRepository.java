package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentTransaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PaymentTransactionRepository extends MongoRepository<PaymentTransaction, UUID>, PaymentTransactionRepositoryCustom {
    long countByStatus(PaymentStatus status);
    List<PaymentTransaction> findTop100ByStatusOrderByCreatedAtDesc(PaymentStatus status);
    List<PaymentTransaction> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
    List<PaymentTransaction> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<PaymentTransaction> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
