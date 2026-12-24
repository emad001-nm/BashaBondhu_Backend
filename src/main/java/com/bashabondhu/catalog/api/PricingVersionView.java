package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.domain.PricingAdjustmentMode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PricingVersionView(UUID id, UUID serviceId, String serviceName, String categorySlug,
        LocalDate effectiveFrom, String lifecycle, BigDecimal defaultPrice, BigDecimal minimumPrice,
        BigDecimal startingPrice, BigDecimal inspectionFee, List<AdditionalChargeView> additionalCharges,
        List<RegionalAdjustmentView> regionalAdjustments, String reason, UUID createdBy, Instant createdAt) {
    public record AdditionalChargeView(String name, BigDecimal amount) {}
    public record RegionalAdjustmentView(UUID locationId, String locationName, PricingAdjustmentMode mode,
            BigDecimal value, String note) {}
}
