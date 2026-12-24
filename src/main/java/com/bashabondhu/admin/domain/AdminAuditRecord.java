package com.bashabondhu.admin.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Entity
@Table(name = "admin_audit_logs", indexes = {
        @Index(name = "ix_admin_audit_actor_time", columnList = "actor_id, occurred_at"),
        @Index(name = "ix_admin_audit_role_time", columnList = "actor_role, occurred_at"),
        @Index(name = "ix_admin_audit_action_time", columnList = "action_type, occurred_at"),
        @Index(name = "ix_admin_audit_entity_time", columnList = "entity_type, entity_id, occurred_at")
})
public class AdminAuditRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "actor_id", nullable = false, updatable = false)
    private UUID actorId;
    @Column(name = "actor_role", length = 32, updatable = false)
    private String actorRole;
    @Column(name = "action_type", nullable = false, length = 80, updatable = false)
    private String actionType;
    @Column(name = "entity_type", nullable = false, length = 80, updatable = false)
    private String entityType;
    @Column(name = "entity_id", nullable = false, length = 64, updatable = false)
    private String entityId;
    @Column(name = "previous_value", length = 2000, updatable = false)
    private String previousValue;
    @Column(name = "new_value", length = 2000, updatable = false)
    private String newValue;
    @Column(name = "remote_address", length = 64, updatable = false)
    private String remoteAddress;
    @Column(name = "user_agent", length = 300, updatable = false)
    private String userAgent;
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
        this.actorRole = currentActorRole();
        this.userAgent = currentUserAgent();
    }

    @PrePersist void onCreate() { occurredAt = Instant.now(); }
    @PreUpdate void rejectUpdate() { throw new IllegalStateException("Audit records are append-only."); }
    @PreRemove void rejectRemoval() { throw new IllegalStateException("Audit records cannot be deleted through the application."); }
    private static String currentActorRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) return null;
        return authentication.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length())).findFirst().orElse(null);
    }
    private static String currentUserAgent() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes requestAttributes) {
            String value = requestAttributes.getRequest().getHeader("User-Agent");
            if (value != null && value.length() > 300) return value.substring(0, 300);
            return value;
        }
        return null;
    }
    public UUID getId() { return id; }
    public UUID getActorId() { return actorId; }
    public String getActorRole() { return actorRole; }
    public String getActionType() { return actionType; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getPreviousValue() { return previousValue; }
    public String getNewValue() { return newValue; }
    public String getRemoteAddress() { return remoteAddress; }
    public String getUserAgent() { return userAgent; }
    public Instant getOccurredAt() { return occurredAt; }
}
