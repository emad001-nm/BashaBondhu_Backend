package com.bashabondhu.payout.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="payout_history",indexes=@Index(name="ix_payout_history_request_time",columnList="payout_id,occurred_at"))
public class PayoutHistory{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="payout_id",nullable=false)private UUID payoutId;
 @Enumerated(EnumType.STRING)@Column(name="previous_status",length=20)private PayoutStatus previousStatus;
 @Enumerated(EnumType.STRING)@Column(name="new_status",nullable=false,length=20)private PayoutStatus newStatus;
 @Column(nullable=false,length=500)private String reason;
 @Column(name="transfer_reference",length=120)private String transferReference;
 @Column(name="changed_by",nullable=false)private UUID changedBy;
 @Column(name="occurred_at",nullable=false,updatable=false)private Instant occurredAt;
 protected PayoutHistory(){}
 public PayoutHistory(UUID payoutId,PayoutStatus previous,PayoutStatus next,String reason,String transferReference,UUID actor){this.payoutId=payoutId;previousStatus=previous;newStatus=next;this.reason=reason;this.transferReference=transferReference;changedBy=actor;occurredAt=Instant.now();}
 public UUID getId(){return id;}public UUID getPayoutId(){return payoutId;}public PayoutStatus getPreviousStatus(){return previousStatus;}public PayoutStatus getNewStatus(){return newStatus;}public String getReason(){return reason;}public String getTransferReference(){return transferReference;}public UUID getChangedBy(){return changedBy;}public Instant getOccurredAt(){return occurredAt;}
}
