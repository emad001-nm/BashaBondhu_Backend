package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.catalog.domain.PricingMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ServiceManagerOperationsViews {
    private ServiceManagerOperationsViews() {}

    public record BookingRow(UUID id, String reference, String serviceName, String categoryName,
            String customerName, String providerName, UUID providerId, String locationName,
            Instant scheduledAt, BigDecimal estimatedPrice, BookingStatus status, boolean delayed,
            String problemTitle, String problemDescription, String customerInstructions,
            String cancellationReason, Instant requestExpiresAt) {}

    public record ProviderRow(UUID id, String name, AccountStatus status, List<String> skills,
            List<String> assignedAreas, long completedJobs, double averageRating, long openComplaints) {}

    public record CustomerRow(UUID id, String name, long bookingCount, long cancelledBookings) {}

    public record CategoryRow(UUID id, UUID parentId, String name, String slug, String description,
            boolean active, long serviceCount, long bookingDemand) {}

    public record ServiceRow(UUID id, String categorySlug, String name, String description,
            PricingMethod pricingMethod, BigDecimal startingPrice, Integer estimatedMinutes,
            boolean active, long bookingDemand) {}
}
