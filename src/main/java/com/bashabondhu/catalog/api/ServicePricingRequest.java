package com.bashabondhu.catalog.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ServicePricingRequest(@NotNull LocalDate effectiveFrom,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal defaultPrice,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal minimumPrice,
        @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal startingPrice,
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal inspectionFee,
        @NotNull @Size(max = 20) List<@Valid AdditionalChargeRequest> additionalCharges,
        @NotNull @Size(max = 100) List<@Valid RegionalAdjustmentRequest> regionalAdjustments,
        @jakarta.validation.constraints.NotBlank @Size(max = 500) String reason) {}
