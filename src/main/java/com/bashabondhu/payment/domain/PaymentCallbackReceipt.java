package com.bashabondhu.payment.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="payment_callback_receipts",indexes={@Index(name="ix_payment_callback_event",columnList="gateway,event_reference"),@Index(name="ix_payment_callback_payment",columnList="payment_id,received_at")})
public class PaymentCallbackReceipt{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="payment_id",nullable=false)private UUID paymentId;
 @Column(nullable=false,length=40)private String gateway;
 @Column(name="event_reference",nullable=false,length=120)private String eventReference;
 @Column(name="duplicate_delivery",nullable=false)private boolean duplicateDelivery;
 @Column(name="received_at",nullable=false,updatable=false)private Instant receivedAt;
 protected PaymentCallbackReceipt(){}
 public PaymentCallbackReceipt(UUID paymentId,String gateway,String eventReference,boolean duplicate){this.paymentId=paymentId;this.gateway=gateway;this.eventReference=eventReference;duplicateDelivery=duplicate;receivedAt=Instant.now();}
 public UUID getId(){return id;}public UUID getPaymentId(){return paymentId;}public String getGateway(){return gateway;}public String getEventReference(){return eventReference;}public boolean isDuplicateDelivery(){return duplicateDelivery;}public Instant getReceivedAt(){return receivedAt;}
}
