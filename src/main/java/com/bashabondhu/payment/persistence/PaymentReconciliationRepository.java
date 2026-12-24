package com.bashabondhu.payment.persistence;
import com.bashabondhu.payment.domain.PaymentReconciliation;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface PaymentReconciliationRepository extends JpaRepository<PaymentReconciliation,UUID>{List<PaymentReconciliation> findByPaymentIdOrderByReconciledAtDesc(UUID paymentId);}
