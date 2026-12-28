package com.bashabondhu.support.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "support_priorities")
@CompoundIndex(name = "ix_support_priority_active_order", def = "{'active': 1, 'sort_order': 1}")
public class SupportPriority {
    @Id private UUID id;
    private String name;
    @Indexed(name = "uk_support_priority_code", unique = true) private String code;
    @Field("sort_order") private int sortOrder;
    @Field("response_target_minutes") private int responseTargetMinutes;
    private boolean active;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected SupportPriority() {}

    public SupportPriority(String name, String code, int order, int target, boolean active) {
        this.id = UUID.randomUUID();
        update(name, code, order, target, active);
    }

    public void update(String name, String code, int order, int target, boolean active) {
        if (name == null || name.isBlank() || name.length() > 80
                || code == null || !code.matches("[A-Z][A-Z0-9_]{1,23}")
                || order < 0 || target < 1 || target > 10080)
            throw new IllegalArgumentException("Priority requires a name, uppercase code, non-negative order and response target from 1 to 10080 minutes.");
        this.name = name.trim();
        this.code = code;
        this.sortOrder = order;
        this.responseTargetMinutes = target;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public int getSortOrder() { return sortOrder; }
    public int getResponseTargetMinutes() { return responseTargetMinutes; }
    public boolean isActive() { return active; }
    public Instant getUpdatedAt() { return updatedAt; }
}
