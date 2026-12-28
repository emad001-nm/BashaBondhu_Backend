package com.bashabondhu.support.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "support_categories")
@CompoundIndex(name = "ix_support_category_active_order", def = "{'active': 1, 'display_order': 1}")
public class SupportCategory {
    @Id private UUID id;
    private String name;
    @Indexed(name = "uk_support_category_slug", unique = true) private String slug;
    private String description;
    @Field("display_order") private int displayOrder;
    private boolean active;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected SupportCategory() {}

    public SupportCategory(String name, String slug, String description, int order, boolean active) {
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
        update(name, slug, description, order, active);
    }

    public void update(String name, String slug, String description, int order, boolean active) {
        if (name == null || name.isBlank() || name.length() > 100
                || slug == null || !slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*") || slug.length() > 120 || order < 0)
            throw new IllegalArgumentException("Category name, lowercase slug and non-negative order are required.");
        this.name = name.trim();
        this.slug = slug;
        this.description = description == null ? null : description.trim();
        this.displayOrder = order;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public int getDisplayOrder() { return displayOrder; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
