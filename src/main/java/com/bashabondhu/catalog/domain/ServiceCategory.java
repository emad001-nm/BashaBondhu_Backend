package com.bashabondhu.catalog.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "service_categories", indexes = {
        @Index(name = "ix_service_categories_parent_active_order", columnList = "parent_id, active, display_order"),
        @Index(name = "ix_service_categories_active_slug", columnList = "active, slug")
})
public class ServiceCategory {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "parent_id")
    private UUID parentId;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, unique = true, length = 140)
    private String slug;
    @Column(length = 1000)
    private String description;
    @Column(name = "image_url", length = 1000)
    private String imageUrl;
    @Column(name = "icon_key", length = 60)
    private String iconKey;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ServiceCategory() {}

    public ServiceCategory(UUID parentId, String name, String slug, String description,
                           String imageUrl, String iconKey, int displayOrder, boolean active) {
        this.parentId = parentId;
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
    }

    public void setActive(boolean active) { this.active = active; }
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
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
