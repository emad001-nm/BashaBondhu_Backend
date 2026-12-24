package com.bashabondhu.payment.persistence;
import com.bashabondhu.payment.domain.PaymentCallbackReceipt;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface PaymentCallbackReceiptRepository extends JpaRepository<PaymentCallbackReceipt,UUID>{long countByDuplicateDeliveryTrue();List<PaymentCallbackReceipt> findByPaymentIdOrderByReceivedAtDesc(UUID paymentId);}
