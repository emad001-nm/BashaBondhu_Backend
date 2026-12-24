package com.bashabondhu.location.api;

import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import java.util.UUID;

public record LocationBrowseView(UUID id, UUID parentId, String name, String code, LocationLevel level,
                                 ServiceCoverageStatus serviceStatus) {}
