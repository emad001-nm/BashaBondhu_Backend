package com.bashabondhu.payment.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="payment_transactions",indexes={
 @Index(name="uk_payment_transaction_id",columnList="transaction_id",unique=true),
 @Index(name="ix_payment_status_created",columnList="status,created_at"),
 @Index(name="ix_payment_gateway_reference",columnList="gateway,gateway_reference"),
 @Index(name="ix_payment_booking",columnList="booking_id")})
public class PaymentTransaction {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="transaction_id",nullable=false,unique=true,length=80) private String transactionId;
 @Column(name="booking_id") private UUID bookingId;
 @Column(name="customer_id",nullable=false) private UUID customerId;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
 @Column(nullable=false,length=3) private String currency;
 @Column(name="payment_method",nullable=false,length=40) private String paymentMethod;
 @Column(nullable=false,length=40) private String gateway;
 @Column(name="gateway_reference",length=120) private String gatewayReference;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private PaymentStatus status;
 @Column(name="failure_reason",length=500) private String failureReason;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected PaymentTransaction(){}
 public PaymentTransaction(String transactionId,UUID bookingId,UUID customerId,BigDecimal amount,String currency,String paymentMethod,String gateway,String gatewayReference,PaymentStatus status,String failureReason){this.transactionId=transactionId;this.bookingId=bookingId;this.customerId=customerId;this.amount=amount;this.currency=currency;this.paymentMethod=paymentMethod;this.gateway=gateway;this.gatewayReference=gatewayReference;this.status=status;this.failureReason=failureReason;}
 public void transition(PaymentStatus next,String gatewayReference,String failureReason){this.status=next;if(gatewayReference!=null&&!gatewayReference.isBlank())this.gatewayReference=gatewayReference.trim();this.failureReason=failureReason;}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;} @PreUpdate void update(){updatedAt=Instant.now();}
 public UUID getId(){return id;}public String getTransactionId(){return transactionId;}public UUID getBookingId(){return bookingId;}public UUID getCustomerId(){return customerId;}public BigDecimal getAmount(){return amount;}public String getCurrency(){return currency;}public String getPaymentMethod(){return paymentMethod;}public String getGateway(){return gateway;}public String getGatewayReference(){return gatewayReference;}public PaymentStatus getStatus(){return status;}public String getFailureReason(){return failureReason;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
