package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.provider.api.PublicProviderView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ServiceDetailsView(
        UUID id,
        String categorySlug,
        String categoryName,
        String parentCategorySlug,
        String parentCategoryName,
        String imageUrl,
        String iconKey,
        String name,
        String slug,
        String description,
        PricingMethod pricingMethod,
        BigDecimal startingPrice,
        Integer estimatedMinutes,
        List<String> includedTasks,
        List<String> excludedTasks,
        List<String> requirements,
        boolean warrantyEligible,
        Integer warrantyDurationDays,
        String warrantyTerms,
        Double averageRating,
        long reviewCount,
        long bookingCount,
        String coverageStatus,
        boolean bookable,
        List<AvailableLocationView> availableLocations,
        List<PublicProviderView> availableProviders,
        List<ServiceReviewView> reviews,
        List<ServiceFaqView> faqs
) {
    public record AvailableLocationView(UUID id, String name, String level, String status) {}

    public record ServiceReviewView(
            UUID id,
            String reviewerName,
            int rating,
            String body,
            Instant createdAt
    ) {}

    public record ServiceFaqView(String question, String answer) {}
}
