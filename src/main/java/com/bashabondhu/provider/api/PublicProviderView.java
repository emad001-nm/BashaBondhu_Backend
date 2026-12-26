package com.bashabondhu.provider.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PublicProviderView(
        UUID id,
        String displayName,
        String photoUrl,
        boolean verified,
        Instant joinedAt,
        Integer yearsOfExperience,
        int experienceMonths,
        String availabilityStatus,
        boolean bookingAvailable,
        Double averageRating,
        long reviewCount,
        long completedJobs,
        BigDecimal startingServicePrice,
        List<String> serviceAreas,
        List<String> categories,
        List<String> skills,
        List<PublicProviderReviewView> recentReviews
) {
    public record PublicProviderReviewView(
            UUID id,
            String reviewerName,
            String serviceName,
            int rating,
            String body,
            Instant createdAt
    ) {}
}
