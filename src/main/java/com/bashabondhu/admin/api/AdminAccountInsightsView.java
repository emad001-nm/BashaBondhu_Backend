package com.bashabondhu.admin.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminAccountInsightsView(
        UUID userId,
        String role,
        BookingStats bookingStats,
        List<BookingSummary> recentBookings,
        ComplaintStats complaintStats,
        List<ComplaintSummary> recentComplaints,
        List<String> suspiciousSignals,
        List<String> serviceCategories,
        List<String> serviceAreas,
        ProviderPerformance providerPerformance
) {
    public record BookingStats(long total, long completed, long active, long cancelled, long disputed,
                               BigDecimal totalValue) {}

    public record BookingSummary(UUID id, String reference, String serviceName, String status,
                                 BigDecimal value, Instant scheduledAt, String cancellationReason) {}

    public record ComplaintStats(long total, long open, long resolved) {}

    public record ComplaintSummary(UUID id, String reference, String kind, String category,
                                   String status, String description, Instant createdAt) {}

    public record ProviderPerformance(long completedJobs, long cancelledJobs, long totalJobs,
                                      BigDecimal averageRating, long reviewCount) {}
}
