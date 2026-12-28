package com.bashabondhu.location.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "locations")
@CompoundIndexes({
        @CompoundIndex(name = "uk_locations_parent_code", def = "{'parent_id': 1, 'code': 1}", unique = true),
        @CompoundIndex(name = "ix_locations_parent_active_name", def = "{'parent_id': 1, 'active': 1, 'name': 1}"),
        @CompoundIndex(name = "ix_locations_active_level_parent", def = "{'active': 1, 'level': 1, 'parent_id': 1, 'name': 1}")
})
public class LocationNode {
    @Id
    private UUID id;
    @Field("parent_id")
    private UUID parentId;
    private String name;
    private String code;
    private LocationLevel level;
    private boolean active = true;
    /** Legacy field retained for document compatibility; serviceability is controlled by service-area coverage rules. */
    @Field("service_available")
    private boolean serviceAvailable = false;
    @Field("regional_operator_id")
    private UUID regionalOperatorId;
    @Field("created_at")
    private Instant createdAt;
    @Field("updated_at")
    private Instant updatedAt;

    protected LocationNode() {}

    public LocationNode(UUID parentId, String name, String code, LocationLevel level, UUID regionalOperatorId) {
        this.id = UUID.randomUUID();
        this.parentId = parentId;
        this.name = name;
        this.code = code;
        this.level = level;
        this.regionalOperatorId = regionalOperatorId;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void update(String name, String code, UUID regionalOperatorId) {
        this.name = name;
        this.code = code;
        this.regionalOperatorId = regionalOperatorId;
        this.updatedAt = Instant.now();
    }

    public void setActive(boolean active) {
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getParentId() { return parentId; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public LocationLevel getLevel() { return level; }
    public boolean isActive() { return active; }
    public UUID getRegionalOperatorId() { return regionalOperatorId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
