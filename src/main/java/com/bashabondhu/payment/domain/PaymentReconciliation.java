package com.bashabondhu.payment.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="payment_reconciliations",indexes=@Index(name="ix_payment_reconciliation_payment_time",columnList="payment_id,reconciled_at"))
public class PaymentReconciliation{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="payment_id",nullable=false)private UUID paymentId;
 @Column(name="gateway_reference",length=120)private String gatewayReference;
 @Column(name="gateway_status",nullable=false,length=40)private String gatewayStatus;
 @Column(nullable=false,length=16)private String result;
 @Column(nullable=false,length=500)private String reason;
 @Column(name="reviewed_by",nullable=false)private UUID reviewedBy;
 @Column(name="reconciled_at",nullable=false,updatable=false)private Instant reconciledAt;
 protected PaymentReconciliation(){}
 public PaymentReconciliation(UUID paymentId,String gatewayReference,String gatewayStatus,String result,String reason,UUID actor){this.paymentId=paymentId;this.gatewayReference=gatewayReference;this.gatewayStatus=gatewayStatus;this.result=result;this.reason=reason;reviewedBy=actor;reconciledAt=Instant.now();}
 public UUID getId(){return id;}public UUID getPaymentId(){return paymentId;}public String getGatewayReference(){return gatewayReference;}public String getGatewayStatus(){return gatewayStatus;}public String getResult(){return result;}public String getReason(){return reason;}public UUID getReviewedBy(){return reviewedBy;}public Instant getReconciledAt(){return reconciledAt;}
}
