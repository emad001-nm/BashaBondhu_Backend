package com.bashabondhu.refund.domain;

import jakarta.persistence.*;import java.math.BigDecimal;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="refund_requests",indexes={@Index(name="ix_refund_reference",columnList="refund_reference",unique=true),@Index(name="ix_refund_status_created",columnList="status,created_at"),@Index(name="ix_refund_payment",columnList="payment_id")})
public class RefundRequest{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="refund_reference",nullable=false,unique=true,length=40)private String refundReference;
 @Column(name="payment_id",nullable=false)private UUID paymentId;
 @Column(name="booking_id")private UUID bookingId;
 @Column(name="requested_by",nullable=false)private UUID requestedBy;
 @Column(name="provider_id")private UUID providerId;
 @Column(nullable=false,precision=12,scale=2)private BigDecimal amount;
 @Column(nullable=false,length=3)private String currency;
 @Column(nullable=false,length=1000)private String requestReason;
 @Column(name="dispute_reference",length=40)private String disputeReference;
 @Column(name="dispute_resolution_summary",length=1500)private String disputeResolutionSummary;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=20)private RefundStatus status;
 @Column(name="execution_reference",length=120)private String executionReference;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected RefundRequest(){}
 public RefundRequest(String ref,UUID paymentId,UUID bookingId,UUID requestedBy,UUID providerId,BigDecimal amount,String currency,String reason,String disputeReference,String disputeSummary){if(ref==null||ref.isBlank()||paymentId==null||requestedBy==null||amount==null||amount.signum()<=0)throw new IllegalArgumentException("Refund reference, payment, requester and a positive amount are required.");if(currency==null||!currency.matches("[A-Z]{3}"))throw new IllegalArgumentException("Refund currency must be a three-letter uppercase code.");refundReference=ref.trim();this.paymentId=paymentId;this.bookingId=bookingId;this.requestedBy=requestedBy;this.providerId=providerId;this.amount=amount;this.currency=currency;requestReason=reason.trim();this.disputeReference=disputeReference;disputeResolutionSummary=disputeSummary;status=RefundStatus.REQUESTED;}
 public void transition(RefundStatus next,String execution){status=next;if(execution!=null&&!execution.isBlank())executionReference=execution.trim();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}@PreUpdate void update(){updatedAt=Instant.now();}
 public UUID getId(){return id;}public String getRefundReference(){return refundReference;}public UUID getPaymentId(){return paymentId;}public UUID getBookingId(){return bookingId;}public UUID getRequestedBy(){return requestedBy;}public UUID getProviderId(){return providerId;}public BigDecimal getAmount(){return amount;}public String getCurrency(){return currency;}public String getRequestReason(){return requestReason;}public String getDisputeReference(){return disputeReference;}public String getDisputeResolutionSummary(){return disputeResolutionSummary;}public RefundStatus getStatus(){return status;}public String getExecutionReference(){return executionReference;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
