package com.bashabondhu.payment.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "payment_callback_receipts")
@CompoundIndexes({
        @CompoundIndex(name = "ix_payment_callback_event", def = "{'gateway': 1, 'event_reference': 1}"),
        @CompoundIndex(name = "ix_payment_callback_payment", def = "{'payment_id': 1, 'received_at': -1}")
})
public class PaymentCallbackReceipt {
    @Id private UUID id;
    @Field("payment_id") private UUID paymentId;
    private String gateway;
    @Field("event_reference") private String eventReference;
    @Field("duplicate_delivery") private boolean duplicateDelivery;
    @Field("received_at") private Instant receivedAt;

    protected PaymentCallbackReceipt() {}

    public PaymentCallbackReceipt(UUID paymentId, String gateway, String eventReference, boolean duplicate) {
        this.id = UUID.randomUUID();
        this.paymentId = paymentId;
        this.gateway = gateway;
        this.eventReference = eventReference;
        this.duplicateDelivery = duplicate;
        this.receivedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public String getGateway() { return gateway; }
    public String getEventReference() { return eventReference; }
    public boolean isDuplicateDelivery() { return duplicateDelivery; }
    public Instant getReceivedAt() { return receivedAt; }
}
