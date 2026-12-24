package com.bashabondhu.dispute.domain;

import jakarta.persistence.*;import java.math.BigDecimal;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="dispute_refund_authorizations",uniqueConstraints={@UniqueConstraint(name="uk_dispute_refund_authorization_case",columnNames="dispute_id")},indexes=@Index(name="ix_dispute_refund_authorization_payment",columnList="payment_id"))
public class DisputeRefundAuthorization {
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="dispute_id",nullable=false,unique=true)private UUID disputeId;
 @Column(name="payment_id",nullable=false)private UUID paymentId;
 @Column(nullable=false,precision=12,scale=2)private BigDecimal amount;
 @Column(nullable=false,length=3)private String currency;
 @Column(nullable=false,length=1000)private String reason;
 @Column(name="authorized_by",nullable=false)private UUID authorizedBy;
 @Column(name="authorized_at",nullable=false,updatable=false)private Instant authorizedAt;
 protected DisputeRefundAuthorization(){}
 public DisputeRefundAuthorization(UUID disputeId,UUID paymentId,BigDecimal amount,String currency,String reason,UUID actor){this.disputeId=disputeId;this.paymentId=paymentId;this.amount=amount;this.currency=currency;this.reason=reason.trim();authorizedBy=actor;authorizedAt=Instant.now();}
 public UUID getId(){return id;}public UUID getDisputeId(){return disputeId;}public UUID getPaymentId(){return paymentId;}public BigDecimal getAmount(){return amount;}public String getCurrency(){return currency;}public String getReason(){return reason;}public UUID getAuthorizedBy(){return authorizedBy;}public Instant getAuthorizedAt(){return authorizedAt;}
}
