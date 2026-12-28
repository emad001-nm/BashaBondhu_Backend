package com.bashabondhu.notification.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Document(collection = "platform_announcements")
@CompoundIndex(name = "ix_announcement_status_schedule", def = "{'status': 1, 'publish_at': -1}")
public class PlatformAnnouncement {
    @Id private UUID id;
    private String title;
    private String body;
    private AnnouncementStatus status;
    private Set<NotificationChannel> channels = new LinkedHashSet<>();
    @Field("publish_at") private Instant publishAt;
    @Field("expires_at") private Instant expiresAt;
    @Field("created_by") private UUID createdBy;
    @Field("updated_by") private UUID updatedBy;
    @Field("created_at") @Indexed(name = "ix_announcement_created") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected PlatformAnnouncement() {}

    public PlatformAnnouncement(String title, String body, Set<NotificationChannel> channels,
                                Instant publishAt, Instant expiresAt, UUID actor) {
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
        update(title, body, channels, publishAt, expiresAt, actor);
        this.createdBy = actor;
        this.status = AnnouncementStatus.DRAFT;
    }

    public void update(String title, String body, Set<NotificationChannel> channels,
                       Instant publishAt, Instant expiresAt, UUID actor) {
        if (title == null || title.isBlank() || title.length() > 140
                || body == null || body.isBlank() || body.length() > 5000)
            throw new IllegalArgumentException("Announcement title and body are required.");
        if (channels == null || channels.isEmpty())
            throw new IllegalArgumentException("Choose at least one notification channel.");
        if (expiresAt != null && publishAt != null && !expiresAt.isAfter(publishAt))
            throw new IllegalArgumentException("Expiry must be after the publish time.");
        this.title = title.trim();
        this.body = body.trim();
        this.channels = new LinkedHashSet<>(channels);
        this.publishAt = publishAt;
        this.expiresAt = expiresAt;
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
        if (status == AnnouncementStatus.PUBLISHED || status == AnnouncementStatus.SCHEDULED) {
            status = publishAt != null && publishAt.isAfter(Instant.now())
                    ? AnnouncementStatus.SCHEDULED : AnnouncementStatus.PUBLISHED;
        }
    }

    public void publish(Instant now) {
        if (status == AnnouncementStatus.ARCHIVED)
            throw new IllegalStateException("Archived announcements cannot be published.");
        this.status = publishAt != null && publishAt.isAfter(now)
                ? AnnouncementStatus.SCHEDULED : AnnouncementStatus.PUBLISHED;
        this.updatedAt = now;
    }

    public void archive() {
        this.status = AnnouncementStatus.ARCHIVED;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public AnnouncementStatus getStatus() { return status; }
    public Set<NotificationChannel> getChannels() { return Collections.unmodifiableSet(channels); }
    public Instant getPublishAt() { return publishAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
