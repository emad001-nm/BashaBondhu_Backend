package com.bashabondhu.servicearea.api;

import com.bashabondhu.location.domain.LocationLevel;
import java.util.UUID;

public record ServiceAreaView(UUID locationId, UUID parentId, String name, String code, LocationLevel level,
        boolean locationActive, boolean explicitlyConfigured, Boolean explicitCoverageActive, boolean covered,
        UUID coverageSourceLocationId, String coverageSourceName, UUID serviceManagerId, String serviceManagerName,
        UUID regionalOperatorId, String regionalOperatorName, int assignedProviders, int availableProviders) {}
