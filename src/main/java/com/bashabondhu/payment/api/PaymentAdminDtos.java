package com.bashabondhu.payment.api;

import com.bashabondhu.payment.domain.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PaymentAdminDtos {
    private PaymentAdminDtos() {}
    public record Summary(long total, long unpaidBookings, long pending, long paid, long failed,
            long refundPending, long partiallyRefunded, long refunded, long duplicateDeliveries,
            long awaitingReconciliation) {}
    public record View(UUID id, String transactionId, UUID bookingId, String bookingReference,
            UUID customerId, String customerName, String customerEmail, BigDecimal amount, String currency,
            String paymentMethod, String gateway, String gatewayReference, PaymentStatus status,
            String failureReason, long duplicateDeliveries, Instant createdAt, Instant updatedAt) {}
    public record Callback(UUID id, String gateway, String eventReference, boolean duplicateDelivery, Instant receivedAt) {}
    public record Reconciliation(UUID id, String gatewayReference, String gatewayStatus, String result,
            String reason, UUID reviewedBy, Instant reconciledAt) {}
    public record StatusHistory(UUID id, PaymentStatus previousStatus, PaymentStatus newStatus,
            String reason, UUID actorId, Instant occurredAt) {}
    public record ReconcileRequest(@NotBlank @Size(max = 120) String gatewayReference,
            @NotBlank @Size(max = 40) String gatewayStatus,
            @NotBlank @Pattern(regexp = "MATCHED|DISCREPANCY") String result,
            @NotBlank @Size(max = 500) String reason) {}
}
