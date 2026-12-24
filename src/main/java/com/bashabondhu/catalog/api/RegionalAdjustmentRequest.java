package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.domain.PricingAdjustmentMode;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record RegionalAdjustmentRequest(@NotNull UUID locationId, @NotNull PricingAdjustmentMode mode,
        @NotNull @Digits(integer = 6, fraction = 2) BigDecimal value, @Size(max = 500) String note) {}
