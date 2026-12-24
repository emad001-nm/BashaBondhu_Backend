package com.bashabondhu.provider.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProviderVerificationDecisionRequest(
        @NotNull ProviderVerificationDecision decision,
        @NotBlank @Size(max = 500) String reason) {}
