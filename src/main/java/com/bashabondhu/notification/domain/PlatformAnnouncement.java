package com.bashabondhu.notification.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.*;
@Entity @Table(name="platform_announcements",indexes={@Index(name="ix_announcement_status_schedule",columnList="status,publish_at"),@Index(name="ix_announcement_created",columnList="created_at")})
public class PlatformAnnouncement{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(nullable=false,length=140)private String title;
 @Column(nullable=false,length=5000)private String body;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=24)private AnnouncementStatus status;
 @ElementCollection(fetch=FetchType.EAGER)@CollectionTable(name="announcement_channels",joinColumns=@JoinColumn(name="announcement_id"))@Enumerated(EnumType.STRING)@Column(name="channel",nullable=false,length=16)private Set<NotificationChannel> channels=new LinkedHashSet<>();
 @Column(name="publish_at")private Instant publishAt;
 @Column(name="expires_at")private Instant expiresAt;
 @Column(name="created_by",nullable=false)private UUID createdBy;
 @Column(name="updated_by",nullable=false)private UUID updatedBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected PlatformAnnouncement(){}
 public PlatformAnnouncement(String title,String body,Set<NotificationChannel> channels,Instant publishAt,Instant expiresAt,UUID actor){update(title,body,channels,publishAt,expiresAt,actor);createdBy=actor;status=AnnouncementStatus.DRAFT;}
 public void update(String title,String body,Set<NotificationChannel> channels,Instant publishAt,Instant expiresAt,UUID actor){if(title==null||title.isBlank()||title.length()>140||body==null||body.isBlank()||body.length()>5000)throw new IllegalArgumentException("Announcement title and body are required.");if(channels==null||channels.isEmpty())throw new IllegalArgumentException("Choose at least one notification channel.");if(expiresAt!=null&&publishAt!=null&&!expiresAt.isAfter(publishAt))throw new IllegalArgumentException("Expiry must be after the publish time.");this.title=title.trim();this.body=body.trim();this.channels=new LinkedHashSet<>(channels);this.publishAt=publishAt;this.expiresAt=expiresAt;updatedBy=actor;updatedAt=Instant.now();if(status==AnnouncementStatus.PUBLISHED||status==AnnouncementStatus.SCHEDULED)status=publishAt!=null&&publishAt.isAfter(Instant.now())?AnnouncementStatus.SCHEDULED:AnnouncementStatus.PUBLISHED;}
 public void publish(Instant now){if(status==AnnouncementStatus.ARCHIVED)throw new IllegalStateException("Archived announcements cannot be published.");status=publishAt!=null&&publishAt.isAfter(now)?AnnouncementStatus.SCHEDULED:AnnouncementStatus.PUBLISHED;updatedAt=now;}
 public void archive(){status=AnnouncementStatus.ARCHIVED;updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public String getTitle(){return title;}public String getBody(){return body;}public AnnouncementStatus getStatus(){return status;}public Set<NotificationChannel> getChannels(){return Collections.unmodifiableSet(channels);}public Instant getPublishAt(){return publishAt;}public Instant getExpiresAt(){return expiresAt;}public UUID getCreatedBy(){return createdBy;}public UUID getUpdatedBy(){return updatedBy;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
