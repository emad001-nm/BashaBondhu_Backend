package com.bashabondhu.refund.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="refund_history",indexes=@Index(name="ix_refund_history_time",columnList="refund_id,occurred_at"))
public class RefundHistory{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="refund_id",nullable=false)private UUID refundId;
 @Enumerated(EnumType.STRING)@Column(name="previous_status",length=20)private RefundStatus previousStatus;
 @Enumerated(EnumType.STRING)@Column(name="new_status",nullable=false,length=20)private RefundStatus newStatus;
 @Column(nullable=false,length=500)private String reason;
 @Column(name="execution_reference",length=120)private String executionReference;
 @Column(name="changed_by",nullable=false)private UUID changedBy;
 @Column(name="occurred_at",nullable=false,updatable=false)private Instant occurredAt;
 protected RefundHistory(){}
 public RefundHistory(UUID id,RefundStatus previous,RefundStatus next,String reason,String execution,UUID actor){refundId=id;previousStatus=previous;newStatus=next;this.reason=reason;executionReference=execution;changedBy=actor;occurredAt=Instant.now();}
 public UUID getId(){return id;}public UUID getRefundId(){return refundId;}public RefundStatus getPreviousStatus(){return previousStatus;}public RefundStatus getNewStatus(){return newStatus;}public String getReason(){return reason;}public String getExecutionReference(){return executionReference;}public UUID getChangedBy(){return changedBy;}public Instant getOccurredAt(){return occurredAt;}
}
