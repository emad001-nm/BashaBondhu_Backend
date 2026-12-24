package com.bashabondhu.servicearea.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProviderAvailabilityRequest(boolean available, @NotBlank @Size(max = 500) String reason) {}
