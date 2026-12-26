package com.bashabondhu.provider.api;

import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProviderCapabilityDecisionRequest(@NotNull ProviderCapabilityStatus status,
        @NotBlank @Size(max = 500) String reason) {}
