package com.bashabondhu.location.api;

import com.bashabondhu.location.domain.LocationLevel;
import java.time.Instant;
import java.util.UUID;

public record LocationView(UUID id, UUID parentId, String name, String code, LocationLevel level,
        boolean active, UUID regionalOperatorId, Instant createdAt, Instant updatedAt) {}
