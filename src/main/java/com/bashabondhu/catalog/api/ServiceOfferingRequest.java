package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.domain.PricingMethod;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ServiceOfferingRequest(
        @NotBlank @Size(max = 80) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "Category must be a lowercase slug") String categorySlug,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 140) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "Slug must use lowercase letters, numbers and hyphens") String slug,
        @NotBlank @Size(max = 2000) String description,
        @NotNull PricingMethod pricingMethod,
        @DecimalMin(value = "0.01", message = "Price must be greater than zero") @Digits(integer = 10, fraction = 2) BigDecimal startingPrice,
        @Min(1) @Max(1440) Integer estimatedMinutes,
        @Size(max = 25) List<@NotBlank @Size(max = 200) String> includedTasks,
        @Size(max = 25) List<@NotBlank @Size(max = 200) String> excludedTasks,
        @Size(max = 25) List<@NotBlank @Size(max = 200) String> requirements,
        boolean warrantyEligible) {

    @AssertTrue(message = "Quotation and inspection services must omit a starting price")
    public boolean isPricingConfigurationValid() {
        if (pricingMethod == null) return true; // @NotNull reports the more specific error.
        boolean acceptsPrice = pricingMethod == PricingMethod.FIXED_PRICE || pricingMethod == PricingMethod.STARTING_FROM;
        return acceptsPrice || startingPrice == null;
    }
}
