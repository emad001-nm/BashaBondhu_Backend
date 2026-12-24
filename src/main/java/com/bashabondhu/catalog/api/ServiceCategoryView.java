package com.bashabondhu.catalog.api;

import java.time.Instant;
import java.util.UUID;

public record ServiceCategoryView(UUID id, UUID parentId, String name, String slug, String description,
        String imageUrl, String iconKey, int displayOrder, boolean active, Instant createdAt, Instant updatedAt) {}
