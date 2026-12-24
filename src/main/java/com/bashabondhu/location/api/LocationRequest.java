package com.bashabondhu.location.api;

import com.bashabondhu.location.domain.LocationLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record LocationRequest(UUID parentId, @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Za-z0-9_-]+", message = "Location code must use letters, numbers, hyphens or underscores") String code, @NotNull LocationLevel level,
        UUID regionalOperatorId) {}
