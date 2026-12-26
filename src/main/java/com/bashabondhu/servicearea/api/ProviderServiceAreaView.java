package com.bashabondhu.servicearea.api;

import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import java.util.UUID;

public record ProviderServiceAreaView(UUID locationId, UUID parentId, String name, String code, LocationLevel level,
        ServiceCoverageStatus coverageStatus, boolean selected, boolean available, Integer travelDistanceKm) {}
