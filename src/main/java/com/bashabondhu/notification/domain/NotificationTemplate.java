package com.bashabondhu.notification.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "notification_templates")
@CompoundIndexes({
        @CompoundIndex(name = "uk_notification_template_event_channel", def = "{'event_type': 1, 'channel': 1}", unique = true),
        @CompoundIndex(name = "ix_notification_template_event", def = "{'event_type': 1, 'active': 1}")
})
public class NotificationTemplate {
    @Id private UUID id;
    @Field("event_type") private NotificationEvent eventType;
    private NotificationChannel channel;
    private String name;
    private String subject;
    private String body;
    private boolean active;
    @Field("updated_by") private UUID updatedBy;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected NotificationTemplate() {}

    public NotificationTemplate(NotificationEvent event, NotificationChannel channel, String name,
                                String subject, String body, boolean active, UUID actor) {
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
        update(event, channel, name, subject, body, active, actor);
    }

    public void update(NotificationEvent event, NotificationChannel channel, String name,
                       String subject, String body, boolean active, UUID actor) {
        if (event == null || channel == null || name == null || name.isBlank() || name.length() > 120
                || body == null || body.isBlank() || body.length() > 4000)
            throw new IllegalArgumentException("Event, channel, template name and message body are required.");
        if (channel == NotificationChannel.EMAIL && (subject == null || subject.isBlank() || subject.length() > 180))
            throw new IllegalArgumentException("Email templates need a subject of up to 180 characters.");
        if (channel != NotificationChannel.EMAIL && subject != null && !subject.isBlank())
            throw new IllegalArgumentException("Only email templates can have a subject.");
        this.eventType = event;
        this.channel = channel;
        this.name = name.trim();
        this.subject = subject == null ? null : subject.trim();
        this.body = body.trim();
        this.active = active;
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public NotificationEvent getEventType() { return eventType; }
    public NotificationChannel getChannel() { return channel; }
    public String getName() { return name; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public boolean isActive() { return active; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
