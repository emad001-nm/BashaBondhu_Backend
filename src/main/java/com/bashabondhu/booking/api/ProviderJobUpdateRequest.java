package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.ProviderJobUpdateType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProviderJobUpdateRequest(
        @NotNull ProviderJobUpdateType type,
        @NotBlank @Size(max = 2000) String description,
        @DecimalMin("0.00") BigDecimal proposedAmount) {}
