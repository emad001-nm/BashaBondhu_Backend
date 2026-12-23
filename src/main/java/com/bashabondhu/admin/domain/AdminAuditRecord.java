package com.bashabondhu.admin.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admin_audit_logs", indexes = {
        @Index(name = "ix_admin_audit_actor_time", columnList = "actor_id, occurred_at"),
        @Index(name = "ix_admin_audit_entity_time", columnList = "entity_type, entity_id, occurred_at")
})
public class AdminAuditRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "actor_id", nullable = false)
    private UUID actorId;
    @Column(name = "action_type", nullable = false, length = 80)
    private String actionType;
    @Column(name = "entity_type", nullable = false, length = 80)
    private String entityType;
    @Column(name = "entity_id", nullable = false, length = 64)
    private String entityId;
    @Column(name = "previous_value", length = 2000)
    private String previousValue;
    @Column(name = "new_value", length = 2000)
    private String newValue;
    @Column(name = "remote_address", length = 64)
    private String remoteAddress;
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AdminAuditRecord() {}

    public AdminAuditRecord(UUID actorId, String actionType, String entityType, String entityId,
                            String previousValue, String newValue, String remoteAddress) {
        this.actorId = actorId;
        this.actionType = actionType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.remoteAddress = remoteAddress;
    }

    @PrePersist void onCreate() { occurredAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getActorId() { return actorId; }
    public String getActionType() { return actionType; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getPreviousValue() { return previousValue; }
    public String getNewValue() { return newValue; }
    public String getRemoteAddress() { return remoteAddress; }
    public Instant getOccurredAt() { return occurredAt; }
}
