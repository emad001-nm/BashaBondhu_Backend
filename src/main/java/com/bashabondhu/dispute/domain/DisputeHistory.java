package com.bashabondhu.dispute.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="dispute_history",indexes=@Index(name="ix_dispute_history_case_time",columnList="dispute_id,occurred_at"))
public class DisputeHistory {
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="dispute_id",nullable=false)private UUID disputeId;
 @Column(name="event_type",nullable=false,length=32)private String eventType;
 @Column(name="previous_value",length=80)private String previousValue;
 @Column(name="new_value",length=120)private String newValue;
 @Column(nullable=false,length=1500)private String reason;
 @Column(name="actor_id",nullable=false)private UUID actorId;
 @Column(name="occurred_at",nullable=false,updatable=false)private Instant occurredAt;
 protected DisputeHistory(){}
 public DisputeHistory(UUID disputeId,String eventType,String previousValue,String newValue,String reason,UUID actorId){this.disputeId=disputeId;this.eventType=eventType;this.previousValue=previousValue;this.newValue=newValue;this.reason=reason;this.actorId=actorId;occurredAt=Instant.now();}
 public UUID getId(){return id;}public UUID getDisputeId(){return disputeId;}public String getEventType(){return eventType;}public String getPreviousValue(){return previousValue;}public String getNewValue(){return newValue;}public String getReason(){return reason;}public UUID getActorId(){return actorId;}public Instant getOccurredAt(){return occurredAt;}
}
