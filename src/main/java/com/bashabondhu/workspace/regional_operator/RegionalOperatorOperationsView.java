package com.bashabondhu.workspace.regional_operator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RegionalOperatorOperationsView {
    private RegionalOperatorOperationsView() {}
    public record LocationRow(UUID id, UUID parentId, String name, String path, String code, String level, boolean active,
                              String coverageStatus, long bookings, long availableProviders) {}
    public record BookingRow(UUID id, String serviceId, String reference, String service, String location, String status,
                             Instant scheduledAt, BigDecimal estimatedPrice, String provider, boolean delayed) {}
    public record ProviderRow(UUID id, String name, String status, String verificationStatus, boolean available, long completedJobs,
                              List<String> services, List<String> areas) {}
    public record CoverageRow(UUID locationId, String location, String level, String status,
                              long providers, long bookings, long unservedRequests) {}
    public record ServiceDemand(String service, long requests, long cancelled) {}
    public record AreaDemand(UUID locationId, String location, long requests, long providers,
                             long unservedRequests, long cancellations) {}
    public record DemandView(List<ServiceDemand> services, List<AreaDemand> areas, long unservedRequests,
                             long cancelledBookings) {}
    public record ComplaintRow(UUID id, String reference, String bookingReference, String category,
                               String status, Instant openedAt, Instant resolvedAt, UUID assignedTo,
                               long resolutionHours) {}
    public record ReportRow(String location, String level, long bookings, long completed,
                            double completionRate, long activeProviders, long cancellations) {}
    public record ReportsView(List<ReportRow> locations, List<ServiceDemand> services,
                              long bookings, long completed, long cancellations, double completionRate,
                              double averageRating) {}
    public record CoverageRequest(UUID locationId, String reason) {}
    public record ActionRequest(String reason) {}
}
