package com.bashabondhu.payment.persistence;

import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepositoryCustom {
    Optional<PaymentTransaction> findByIdForUpdate(UUID id);
    long countAwaitingReconciliation();
    long countUnpaidBookings();
    Page<PaymentTransaction> search(String term, PaymentStatus status, boolean failedOnly,
                                    boolean awaitingReconciliation, Pageable pageable);
}
