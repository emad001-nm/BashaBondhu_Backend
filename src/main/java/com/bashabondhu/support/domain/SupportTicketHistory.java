package com.bashabondhu.support.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="support_ticket_history",indexes=@Index(name="ix_support_history_ticket_time",columnList="ticket_id,occurred_at"))
public class SupportTicketHistory{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="ticket_id",nullable=false)private UUID ticketId;
 @Column(name="action_type",nullable=false,length=32)private String actionType;
 @Column(name="previous_value",length=100)private String previousValue;
 @Column(name="new_value",length=150)private String newValue;
 @Column(nullable=false,length=1000)private String reason;
 @Column(name="actor_id",nullable=false)private UUID actorId;
 @Column(name="occurred_at",nullable=false,updatable=false)private Instant occurredAt;
 protected SupportTicketHistory(){}
 public SupportTicketHistory(UUID ticket,String action,String previous,String next,String reason,UUID actor){ticketId=ticket;actionType=action;previousValue=previous;newValue=next;this.reason=reason;actorId=actor;occurredAt=Instant.now();}
 public UUID getId(){return id;}public UUID getTicketId(){return ticketId;}public String getActionType(){return actionType;}public String getPreviousValue(){return previousValue;}public String getNewValue(){return newValue;}public String getReason(){return reason;}public UUID getActorId(){return actorId;}public Instant getOccurredAt(){return occurredAt;}
}
