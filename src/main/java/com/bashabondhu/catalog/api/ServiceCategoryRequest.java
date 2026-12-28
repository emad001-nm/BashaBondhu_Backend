package com.bashabondhu.catalog.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ServiceCategoryRequest(UUID parentId,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 140) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "Use a lowercase URL slug") String slug,
        @Size(max = 1000) String description,
        @Size(max = 1000) @Pattern(regexp = "^$|https://[^\\s]+", message = "Image URL must use HTTPS; use the Cloudinary upload for category images") String imageUrl,
        @Pattern(regexp = "^$|[A-Za-z][A-Za-z0-9-]{0,59}", message = "Icon key contains unsupported characters") @Size(max = 60) String iconKey,
        @Min(0) @Max(100000) int displayOrder) {}
