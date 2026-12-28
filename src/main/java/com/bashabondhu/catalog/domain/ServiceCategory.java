package com.bashabondhu.catalog.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Document(collection = "service_categories")
@CompoundIndexes({
        @CompoundIndex(name = "ix_service_categories_parent_active_order", def = "{'parent_id': 1, 'active': 1, 'display_order': 1}"),
        @CompoundIndex(name = "ix_service_categories_active_slug", def = "{'active': 1, 'slug': 1}")
})
public class ServiceCategory {
    @Id
    private UUID id;
    @Field("parent_id")
    private UUID parentId;
    private String name;
    @Indexed(unique = true)
    private String slug;
    private String description;
    @Field("image_url")
    private String imageUrl;
    @Field("icon_key")
    private String iconKey;
    @Field("display_order")
    private int displayOrder;
    private boolean active;
    @Field("created_at")
    private Instant createdAt;
    @Field("updated_at")
    private Instant updatedAt;

    protected ServiceCategory() {}

    public ServiceCategory(UUID parentId, String name, String slug, String description,
                           String imageUrl, String iconKey, int displayOrder, boolean active) {
        this.id = UUID.randomUUID();
        this.parentId = parentId;
        this.createdAt = Instant.now();
        updateDetails(name, slug, description, imageUrl, iconKey, displayOrder);
        this.active = active;
    }

    public ServiceCategory(UUID id, UUID parentId, String name, String slug, String description,
                           String imageUrl, String iconKey, int displayOrder, boolean active,
                           Instant createdAt, Instant updatedAt) {
        this(parentId, name, slug, description, imageUrl, iconKey, displayOrder, active);
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void updateDetails(String name, String slug, String description, String imageUrl, String iconKey, int displayOrder) {
        this.name = required(name, "Category name is required.");
        this.slug = required(slug, "Category slug is required.").toLowerCase(Locale.ROOT);
        this.description = description == null || description.isBlank() ? null : description.trim();
        this.imageUrl = imageUrl == null || imageUrl.isBlank() ? null : imageUrl.trim();
        this.iconKey = iconKey == null || iconKey.isBlank() ? null : iconKey.trim();
        if (displayOrder < 0) throw new IllegalArgumentException("Display order cannot be negative.");
        this.displayOrder = displayOrder;
        this.updatedAt = Instant.now();
    }

    public void setActive(boolean active) {
        this.active = active;
        this.updatedAt = Instant.now();
    }

    private static String required(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }

    public UUID getId() { return id; }
    public UUID getParentId() { return parentId; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public String getImageUrl() { return imageUrl; }
    public String getIconKey() { return iconKey; }
    public int getDisplayOrder() { return displayOrder; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
