package com.bashabondhu.provider.api;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Public-facing provider profile DTO for Section 3.5.
 * Strictly excludes private documents, NID details, phone numbers, email addresses,
 * and internal verification records.
 */
public record ProviderPublicProfileView(
        UUID id,
        String displayName,
        String photoUrl,
        boolean verified,
        String introduction,
        List<String> skills,
        Integer yearsOfExperience,
        String educationTraining,
        List<String> languages,
        int experienceMonths,
        Instant joinedAt,
        List<CategorySummary> serviceCategories,
        List<ServiceAreaSummary> serviceAreas,
        List<ScheduleDayView> workingSchedule,
        List<BlockedDateView> blockedDates,
        Double averageRating,
        long reviewCount,
        Map<Integer, Long> ratingBreakdown,
        long completedJobs,
        BigDecimal startingServicePrice,
        List<ProviderReviewView> reviews,
        List<PortfolioItemView> portfolioImages,
        List<WarrantySummary> warrantyItems,
        boolean bookingAvailable,
        String availabilityStatus
) {
    public record CategorySummary(String slug, String name) {}

    public record ServiceAreaSummary(UUID id, String name, String coverageStatus) {}

    public record ScheduleDayView(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
            LocalTime breakStart, LocalTime breakEnd, boolean active) {}

    public record BlockedDateView(java.time.LocalDate date, boolean holiday, String label) {}

    public record PortfolioItemView(UUID itemId, String imageUrl, String title, String description,
            String serviceCategory, java.time.LocalDate completedAt, String caption,
            com.bashabondhu.provider.domain.PortfolioReviewStatus reviewStatus, String rejectionReason) {}

    public record ProviderReviewView(
            UUID id,
            String reviewerName,
            String serviceName,
            int rating,
            String body,
            String providerResponse,
            Instant createdAt
    ) {}

    public record WarrantySummary(UUID serviceId, String serviceName, int durationDays, String terms) {}
}
