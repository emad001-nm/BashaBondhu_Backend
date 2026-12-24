package com.bashabondhu.notification.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="notification_deliveries",indexes={@Index(name="ix_notification_delivery_status_time",columnList="status,created_at"),@Index(name="ix_notification_delivery_event",columnList="event_type,created_at")})
public class NotificationDelivery{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="recipient_id")private UUID recipientId;
 @Enumerated(EnumType.STRING)@Column(name="event_type",nullable=false,length=40)private NotificationEvent eventType;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=16)private NotificationChannel channel;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=16)private NotificationDeliveryStatus status;
 @Column(name="provider_reference",length=160)private String providerReference;
 @Column(name="failure_reason",length=500)private String failureReason;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 protected NotificationDelivery(){}
 public NotificationDelivery(UUID recipient,NotificationEvent event,NotificationChannel channel,NotificationDeliveryStatus status,String reference,String failure){recipientId=recipient;eventType=event;this.channel=channel;this.status=status;providerReference=reference;failureReason=failure;createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public UUID getRecipientId(){return recipientId;}public NotificationEvent getEventType(){return eventType;}public NotificationChannel getChannel(){return channel;}public NotificationDeliveryStatus getStatus(){return status;}public String getProviderReference(){return providerReference;}public String getFailureReason(){return failureReason;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
