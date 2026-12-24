package com.bashabondhu.notification.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="notification_rules",indexes=@Index(name="ix_notification_rule_event",columnList="event_type,enabled"),uniqueConstraints=@UniqueConstraint(name="uk_notification_rule_event_channel",columnNames={"event_type","channel"}))
public class NotificationRule{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Enumerated(EnumType.STRING)@Column(name="event_type",nullable=false,length=40)private NotificationEvent eventType;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=16)private NotificationChannel channel;
 @Column(nullable=false)private boolean enabled;
 @Column(name="updated_by",nullable=false)private UUID updatedBy;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected NotificationRule(){}
 public NotificationRule(NotificationEvent event,NotificationChannel channel,boolean enabled,UUID actor){set(event,channel,enabled,actor);}
 public void set(NotificationEvent event,NotificationChannel channel,boolean enabled,UUID actor){eventType=event;this.channel=channel;this.enabled=enabled;updatedBy=actor;updatedAt=Instant.now();}
 public UUID getId(){return id;}public NotificationEvent getEventType(){return eventType;}public NotificationChannel getChannel(){return channel;}public boolean isEnabled(){return enabled;}public UUID getUpdatedBy(){return updatedBy;}public Instant getUpdatedAt(){return updatedAt;}
}
