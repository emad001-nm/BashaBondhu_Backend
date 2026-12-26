package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentTransaction;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID>, JpaSpecificationExecutor<PaymentTransaction> {
    long countByStatus(PaymentStatus status);
    List<PaymentTransaction> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
    List<PaymentTransaction> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from PaymentTransaction payment where payment.id = :id")
    Optional<PaymentTransaction> findByIdForUpdate(@Param("id") UUID id);

    @Query(value = "select count(*) from payment_transactions p where p.status in ('PENDING','FAILED') "
            + "and not exists(select 1 from payment_reconciliations r where r.payment_id=p.id)", nativeQuery = true)
    long countAwaitingReconciliation();

    @Query(value = "select count(*) from bookings b where b.status in ('CUSTOMER_CONFIRMED','CLOSED') "
            + "and not exists(select 1 from payment_transactions p where p.booking_id=b.id)", nativeQuery = true)
    long countUnpaidBookings();
}
