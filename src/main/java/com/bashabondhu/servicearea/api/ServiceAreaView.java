package com.bashabondhu.servicearea.api;

import com.bashabondhu.location.domain.LocationLevel;
import java.util.UUID;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;

public record ServiceAreaView(UUID locationId, UUID parentId, String name, String code, LocationLevel level,
        boolean locationActive, boolean explicitlyConfigured, Boolean explicitCoverageActive,
        ServiceCoverageStatus explicitCoverageStatus, ServiceCoverageStatus coverageStatus, boolean covered,
        UUID coverageSourceLocationId, String coverageSourceName, UUID serviceManagerId, String serviceManagerName,
        UUID regionalOperatorId, String regionalOperatorName, int assignedProviders, int availableProviders) {}
