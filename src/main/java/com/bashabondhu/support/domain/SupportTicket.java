package com.bashabondhu.support.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="support_tickets",indexes={@Index(name="ix_support_ticket_status_created",columnList="status,created_at"),@Index(name="ix_support_ticket_assignee_status",columnList="assigned_agent_id,status"),@Index(name="ix_support_ticket_category",columnList="category_id")},uniqueConstraints=@UniqueConstraint(name="uk_support_ticket_reference",columnNames="ticket_reference"))
public class SupportTicket{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="ticket_reference",nullable=false,unique=true,length=32)private String ticketReference;
 @Column(name="requester_id",nullable=false)private UUID requesterId;
 @Column(name="booking_id")private UUID bookingId;
 @Column(name="category_id",nullable=false)private UUID categoryId;
 @Column(name="priority_id",nullable=false)private UUID priorityId;
 @Column(nullable=false,length=180)private String subject;
 @Column(nullable=false,length=5000)private String description;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=24)private SupportTicketStatus status;
 @Column(name="assigned_agent_id")private UUID assignedAgentId;
 @Column(nullable=false)private boolean escalated;
 @Column(name="escalation_reason",length=500)private String escalationReason;
 @Column(name="escalated_at")private Instant escalatedAt;
 @Column(name="first_response_at")private Instant firstResponseAt;
 @Column(name="resolved_at")private Instant resolvedAt;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected SupportTicket(){}
 public SupportTicket(String reference,UUID requester,UUID category,UUID priority,String subject,String description){this(reference,requester,null,category,priority,subject,description);}
 public SupportTicket(String reference,UUID requester,UUID booking,UUID category,UUID priority,String subject,String description){ticketReference=reference;requesterId=requester;bookingId=booking;categoryId=category;priorityId=priority;this.subject=subject.trim();this.description=description.trim();status=SupportTicketStatus.OPEN;}
 public void assign(UUID agent){assignedAgentId=agent;updatedAt=Instant.now();}
 public void changeStatus(SupportTicketStatus next){status=next;Instant now=Instant.now();if(next==SupportTicketStatus.IN_PROGRESS&&firstResponseAt==null)firstResponseAt=now;if(next==SupportTicketStatus.RESOLVED||next==SupportTicketStatus.CLOSED)resolvedAt=now;else resolvedAt=null;updatedAt=now;}
 public void recordAgentResponse(){if(firstResponseAt==null)firstResponseAt=Instant.now();updatedAt=Instant.now();}
 public void escalate(String reason){if(status==SupportTicketStatus.RESOLVED||status==SupportTicketStatus.CLOSED)throw new IllegalStateException("Resolved tickets cannot be escalated.");escalated=true;escalationReason=reason.trim();escalatedAt=Instant.now();touchResponse();}
 private void touchResponse(){updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}public UUID getId(){return id;}public String getTicketReference(){return ticketReference;}public UUID getRequesterId(){return requesterId;}public UUID getBookingId(){return bookingId;}public UUID getCategoryId(){return categoryId;}public UUID getPriorityId(){return priorityId;}public String getSubject(){return subject;}public String getDescription(){return description;}public SupportTicketStatus getStatus(){return status;}public UUID getAssignedAgentId(){return assignedAgentId;}public boolean isEscalated(){return escalated;}public String getEscalationReason(){return escalationReason;}public Instant getEscalatedAt(){return escalatedAt;}public Instant getFirstResponseAt(){return firstResponseAt;}public Instant getResolvedAt(){return resolvedAt;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
