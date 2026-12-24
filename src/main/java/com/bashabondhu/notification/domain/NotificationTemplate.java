package com.bashabondhu.notification.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="notification_templates",indexes=@Index(name="ix_notification_template_event",columnList="event_type,active"),uniqueConstraints=@UniqueConstraint(name="uk_notification_template_event_channel",columnNames={"event_type","channel"}))
public class NotificationTemplate{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Enumerated(EnumType.STRING)@Column(name="event_type",nullable=false,length=40)private NotificationEvent eventType;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=16)private NotificationChannel channel;
 @Column(nullable=false,length=120)private String name;
 @Column(length=180)private String subject;
 @Column(nullable=false,length=4000)private String body;
 @Column(nullable=false)private boolean active;
 @Column(name="updated_by",nullable=false)private UUID updatedBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected NotificationTemplate(){}
 public NotificationTemplate(NotificationEvent event,NotificationChannel channel,String name,String subject,String body,boolean active,UUID actor){update(event,channel,name,subject,body,active,actor);}
 public void update(NotificationEvent event,NotificationChannel channel,String name,String subject,String body,boolean active,UUID actor){if(event==null||channel==null||name==null||name.isBlank()||name.length()>120||body==null||body.isBlank()||body.length()>4000)throw new IllegalArgumentException("Event, channel, template name and message body are required.");if(channel==NotificationChannel.EMAIL&&(subject==null||subject.isBlank()||subject.length()>180))throw new IllegalArgumentException("Email templates need a subject of up to 180 characters.");if(channel!=NotificationChannel.EMAIL&&subject!=null&&!subject.isBlank())throw new IllegalArgumentException("Only email templates can have a subject.");this.eventType=event;this.channel=channel;this.name=name.trim();this.subject=subject==null?null:subject.trim();this.body=body.trim();this.active=active;updatedBy=actor;updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public NotificationEvent getEventType(){return eventType;}public NotificationChannel getChannel(){return channel;}public String getName(){return name;}public String getSubject(){return subject;}public String getBody(){return body;}public boolean isActive(){return active;}public UUID getUpdatedBy(){return updatedBy;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
