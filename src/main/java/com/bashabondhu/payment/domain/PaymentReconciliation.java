package com.bashabondhu.payment.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "payment_reconciliations")
@CompoundIndex(name = "ix_payment_reconciliation_payment_time", def = "{'payment_id': 1, 'reconciled_at': -1}")
public class PaymentReconciliation {
    @Id private UUID id;
    @Field("payment_id") private UUID paymentId;
    @Field("gateway_reference") private String gatewayReference;
    @Field("gateway_status") private String gatewayStatus;
    private String result;
    private String reason;
    @Field("reviewed_by") private UUID reviewedBy;
    @Field("reconciled_at") private Instant reconciledAt;

    protected PaymentReconciliation() {}

    public PaymentReconciliation(UUID paymentId, String gatewayReference, String gatewayStatus,
                                 String result, String reason, UUID actor) {
        this.id = UUID.randomUUID();
        this.paymentId = paymentId;
        this.gatewayReference = gatewayReference;
        this.gatewayStatus = gatewayStatus;
        this.result = result;
        this.reason = reason;
        this.reviewedBy = actor;
        this.reconciledAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public String getGatewayReference() { return gatewayReference; }
    public String getGatewayStatus() { return gatewayStatus; }
    public String getResult() { return result; }
    public String getReason() { return reason; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReconciledAt() { return reconciledAt; }
}
