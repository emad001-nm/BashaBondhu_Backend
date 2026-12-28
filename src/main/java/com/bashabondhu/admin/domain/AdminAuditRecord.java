package com.bashabondhu.admin.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Document(collection = "admin_audit_logs")
@CompoundIndexes({
        @CompoundIndex(name = "ix_admin_audit_actor_time", def = "{'actor_id': 1, 'occurred_at': -1}"),
        @CompoundIndex(name = "ix_admin_audit_role_time", def = "{'actor_role': 1, 'occurred_at': -1}"),
        @CompoundIndex(name = "ix_admin_audit_action_time", def = "{'action_type': 1, 'occurred_at': -1}"),
        @CompoundIndex(name = "ix_admin_audit_entity_time", def = "{'entity_type': 1, 'entity_id': 1, 'occurred_at': -1}")
})
public class AdminAuditRecord {
    @Id
    private UUID id;
    @Field("actor_id")
    private UUID actorId;
    @Field("actor_role")
    private String actorRole;
    @Field("action_type")
    private String actionType;
    @Field("entity_type")
    private String entityType;
    @Field("entity_id")
    private String entityId;
    @Field("previous_value")
    private String previousValue;
    @Field("new_value")
    private String newValue;
    @Field("remote_address")
    private String remoteAddress;
    @Field("user_agent")
    private String userAgent;
    @Field("occurred_at")
    private Instant occurredAt;

    protected AdminAuditRecord() {}

    public AdminAuditRecord(UUID actorId, String actionType, String entityType, String entityId,
                            String previousValue, String newValue, String remoteAddress) {
        this.id = UUID.randomUUID();
        this.actorId = actorId;
        this.actionType = actionType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.remoteAddress = remoteAddress;
        this.actorRole = currentActorRole();
        this.userAgent = currentUserAgent();
        this.occurredAt = Instant.now();
    }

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
