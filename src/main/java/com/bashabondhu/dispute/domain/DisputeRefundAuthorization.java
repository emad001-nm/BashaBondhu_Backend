package com.bashabondhu.dispute.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "dispute_refund_authorizations")
public class DisputeRefundAuthorization {
    @Id private UUID id;
    @Field("dispute_id") @Indexed(name = "uk_dispute_refund_authorization_case", unique = true) private UUID disputeId;
    @Field("payment_id") @Indexed(name = "ix_dispute_refund_authorization_payment") private UUID paymentId;
    private BigDecimal amount;
    private String currency;
    private String reason;
    @Field("authorized_by") private UUID authorizedBy;
    @Field("authorized_at") private Instant authorizedAt;

    protected DisputeRefundAuthorization() {}

    public DisputeRefundAuthorization(UUID disputeId, UUID paymentId, BigDecimal amount,
                                      String currency, String reason, UUID actor) {
        this.id = UUID.randomUUID();
        this.disputeId = disputeId;
        this.paymentId = paymentId;
        this.amount = amount;
        this.currency = currency;
        this.reason = reason.trim();
        this.authorizedBy = actor;
        this.authorizedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getDisputeId() { return disputeId; }
    public UUID getPaymentId() { return paymentId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getReason() { return reason; }
    public UUID getAuthorizedBy() { return authorizedBy; }
    public Instant getAuthorizedAt() { return authorizedAt; }
}
