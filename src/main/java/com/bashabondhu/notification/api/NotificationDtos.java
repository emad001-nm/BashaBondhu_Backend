package com.bashabondhu.notification.api;
import com.bashabondhu.notification.domain.*;import jakarta.validation.constraints.*;import java.time.Instant;import java.util.*;
public final class NotificationDtos{private NotificationDtos(){}
 public record Summary(long announcements,long publishedAnnouncements,long templates,long activeRules,long queued,long sent,long delivered,long failed){}
 public record Template(UUID id,NotificationEvent eventType,NotificationChannel channel,String name,String subject,String body,boolean active,Instant updatedAt){}
 public record TemplateRequest(@NotNull NotificationEvent eventType,@NotNull NotificationChannel channel,@NotBlank @Size(max=120)String name,@Size(max=180)String subject,@NotBlank @Size(max=4000)String body,boolean active){}
 public record Rule(UUID id,NotificationEvent eventType,NotificationChannel channel,boolean enabled,boolean integrated,Instant updatedAt){}
 public record RuleRequest(@NotNull NotificationEvent eventType,@NotNull NotificationChannel channel,boolean enabled){}
 public record Announcement(UUID id,String title,String body,AnnouncementStatus status,Set<NotificationChannel> channels,Instant publishAt,Instant expiresAt,UUID createdBy,Instant createdAt,Instant updatedAt){}
 public record AnnouncementRequest(@NotBlank @Size(max=140)String title,@NotBlank @Size(max=5000)String body,@NotEmpty Set<NotificationChannel> channels,Instant publishAt,Instant expiresAt){}
 public record Delivery(UUID id,UUID recipientId,NotificationEvent eventType,NotificationChannel channel,NotificationDeliveryStatus status,String providerReference,String failureReason,Instant createdAt,Instant updatedAt){}
 public record ChannelCapability(NotificationChannel channel,boolean integrated,String status,String description){}
}
