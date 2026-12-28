package com.bashabondhu.notification.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "notification_deliveries")
@CompoundIndexes({
        @CompoundIndex(name = "ix_notification_delivery_status_time", def = "{'status': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_notification_delivery_event", def = "{'event_type': 1, 'created_at': -1}")
})
public class NotificationDelivery {
    @Id private UUID id;
    @Field("recipient_id") private UUID recipientId;
    @Field("event_type") private NotificationEvent eventType;
    private NotificationChannel channel;
    private NotificationDeliveryStatus status;
    @Field("provider_reference") private String providerReference;
    @Field("failure_reason") private String failureReason;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;

    protected NotificationDelivery() {}

    public NotificationDelivery(UUID recipient, NotificationEvent event, NotificationChannel channel,
                                NotificationDeliveryStatus status, String reference, String failure) {
        this.id = UUID.randomUUID();
        this.recipientId = recipient;
        this.eventType = event;
        this.channel = channel;
        this.status = status;
        this.providerReference = reference;
        this.failureReason = failure;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getRecipientId() { return recipientId; }
    public NotificationEvent getEventType() { return eventType; }
    public NotificationChannel getChannel() { return channel; }
    public NotificationDeliveryStatus getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
