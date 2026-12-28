package com.bashabondhu.notification.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "notification_rules")
@CompoundIndexes({
        @CompoundIndex(name = "uk_notification_rule_event_channel", def = "{'event_type': 1, 'channel': 1}", unique = true),
        @CompoundIndex(name = "ix_notification_rule_event", def = "{'event_type': 1, 'enabled': 1}")
})
public class NotificationRule {
    @Id private UUID id;
    @Field("event_type") private NotificationEvent eventType;
    private NotificationChannel channel;
    private boolean enabled;
    @Field("updated_by") private UUID updatedBy;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected NotificationRule() {}

    public NotificationRule(NotificationEvent event, NotificationChannel channel, boolean enabled, UUID actor) {
        this.id = UUID.randomUUID();
        set(event, channel, enabled, actor);
    }

    public void set(NotificationEvent event, NotificationChannel channel, boolean enabled, UUID actor) {
        this.eventType = event;
        this.channel = channel;
        this.enabled = enabled;
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public NotificationEvent getEventType() { return eventType; }
    public NotificationChannel getChannel() { return channel; }
    public boolean isEnabled() { return enabled; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
