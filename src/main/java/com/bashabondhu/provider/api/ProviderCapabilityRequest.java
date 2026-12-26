package com.bashabondhu.provider.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ProviderCapabilityRequest(@NotNull @Min(0) @Max(60) Integer experienceYears,
        @DecimalMin(value = "0.00") BigDecimal proposedPrice, @NotNull Boolean enabled) {}
