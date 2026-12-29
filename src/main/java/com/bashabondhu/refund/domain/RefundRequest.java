package com.bashabondhu.refund.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "refund_requests")
@CompoundIndex(name = "ix_refund_status_created", def = "{'status': 1, 'created_at': -1}")
public class RefundRequest {
    @Id private UUID id;
    @Field("refund_reference") @Indexed(name = "ix_refund_reference", unique = true) private String refundReference;
    @Field("payment_id") @Indexed(name = "ix_refund_payment") private UUID paymentId;
    @Field("booking_id") private UUID bookingId;
    @Field("requested_by") private UUID requestedBy;
    @Field("provider_id") private UUID providerId;
    private BigDecimal amount;
    private String currency;
    @Field("request_reason") private String requestReason;
    @Field("dispute_reference") private String disputeReference;
    @Field("dispute_resolution_summary") private String disputeResolutionSummary;
    private RefundStatus status;
    @Field("execution_reference") private String executionReference;
    @Field("created_at") @Indexed(name = "ix_refund_created") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected RefundRequest() {}

    public RefundRequest(String ref, UUID paymentId, UUID bookingId, UUID requestedBy, UUID providerId,
                         BigDecimal amount, String currency, String reason,
                         String disputeReference, String disputeSummary) {
        if (ref == null || ref.isBlank() || paymentId == null || requestedBy == null || amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Refund reference, payment, requester and a positive amount are required.");
        if (currency == null || !currency.matches("[A-Z]{3}"))
            throw new IllegalArgumentException("Refund currency must be a three-letter uppercase code.");
        this.id = UUID.randomUUID();
        this.refundReference = ref.trim();
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.requestedBy = requestedBy;
        this.providerId = providerId;
        this.amount = amount;
        this.currency = currency;
        this.requestReason = reason.trim();
        this.disputeReference = disputeReference;
        this.disputeResolutionSummary = disputeSummary;
        this.status = RefundStatus.REQUESTED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void transition(RefundStatus next, String execution) {
        this.status = next;
        if (execution != null && !execution.isBlank()) this.executionReference = execution.trim();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRefundReference() { return refundReference; }
    public UUID getPaymentId() { return paymentId; }
    public UUID getBookingId() { return bookingId; }
    public UUID getRequestedBy() { return requestedBy; }
    public UUID getProviderId() { return providerId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getRequestReason() { return requestReason; }
    public String getDisputeReference() { return disputeReference; }
    public String getDisputeResolutionSummary() { return disputeResolutionSummary; }
    public RefundStatus getStatus() { return status; }
    public String getExecutionReference() { return executionReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
