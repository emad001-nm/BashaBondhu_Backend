package com.bashabondhu.payment.api;

import com.bashabondhu.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PaymentWorkflowDtos {
    private PaymentWorkflowDtos() {}
    public record View(UUID id, String transactionId, UUID bookingId, String bookingReference,
            BigDecimal amount, String currency, String paymentMethod, PaymentStatus status,
            Instant createdAt, Instant updatedAt) {}
}
