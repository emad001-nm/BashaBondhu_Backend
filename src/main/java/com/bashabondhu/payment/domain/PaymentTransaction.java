package com.bashabondhu.payment.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "payment_transactions")
@CompoundIndexes({
        @CompoundIndex(name = "ix_payment_status_created", def = "{'status': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_payment_gateway_reference", def = "{'gateway': 1, 'gateway_reference': 1}"),
        @CompoundIndex(name = "ix_payment_booking", def = "{'booking_id': 1}"),
        @CompoundIndex(name = "ix_payment_customer_created", def = "{'customer_id': 1, 'created_at': -1}")
})
public class PaymentTransaction {
    @Id private UUID id;
    @Field("transaction_id") @Indexed(name = "uk_payment_transaction_id", unique = true) private String transactionId;
    @Field("booking_id") private UUID bookingId;
    @Field("customer_id") private UUID customerId;
    private BigDecimal amount;
    private String currency;
    @Field("payment_method") private String paymentMethod;
    private String gateway;
    @Field("gateway_reference") private String gatewayReference;
    private PaymentStatus status;
    @Field("failure_reason") private String failureReason;
    @Field("created_at") @Indexed(name = "ix_payment_created") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected PaymentTransaction() {}

    public PaymentTransaction(String transactionId, UUID bookingId, UUID customerId, BigDecimal amount,
                              String currency, String paymentMethod, String gateway, String gatewayReference,
                              PaymentStatus status, String failureReason) {
        this.id = UUID.randomUUID();
        this.transactionId = transactionId;
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.amount = amount;
        this.currency = currency;
        this.paymentMethod = paymentMethod;
        this.gateway = gateway;
        this.gatewayReference = gatewayReference;
        this.status = status;
        this.failureReason = failureReason;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void transition(PaymentStatus next, String gatewayReference, String failureReason) {
        this.status = next;
        if (gatewayReference != null && !gatewayReference.isBlank()) this.gatewayReference = gatewayReference.trim();
        this.failureReason = failureReason;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getTransactionId() { return transactionId; }
    public UUID getBookingId() { return bookingId; }
    public UUID getCustomerId() { return customerId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getGateway() { return gateway; }
    public String getGatewayReference() { return gatewayReference; }
    public PaymentStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
