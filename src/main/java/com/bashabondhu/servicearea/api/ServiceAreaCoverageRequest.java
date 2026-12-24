package com.bashabondhu.servicearea.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ServiceAreaCoverageRequest(boolean active, UUID managerId, UUID regionalOperatorId,
        @NotBlank @Size(max = 500) String reason) {}
