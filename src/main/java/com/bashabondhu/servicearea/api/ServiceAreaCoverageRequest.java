package com.bashabondhu.servicearea.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;

public record ServiceAreaCoverageRequest(boolean active, ServiceCoverageStatus status, UUID managerId, UUID regionalOperatorId,
        @NotBlank @Size(max = 500) String reason) {}
