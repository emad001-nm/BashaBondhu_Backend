package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.catalog.domain.PricingAdjustmentMode;
import com.bashabondhu.quotation.domain.QuotationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

public final class ServiceManagerInsightsViews {
    private ServiceManagerInsightsViews() {}
    public record PriceRow(UUID serviceId, String serviceName, String categorySlug, LocalDate effectiveFrom,
            BigDecimal defaultPrice, BigDecimal minimumPrice, BigDecimal startingPrice, BigDecimal inspectionFee,
            UUID responsibleUserId, String responsibleUserName, String reason, List<RegionalPrice> regionalAdjustments) {}
    public record RegionalPrice(UUID locationId, String locationName, PricingAdjustmentMode mode, BigDecimal value, String note) {}
    public record PriceOptions(List<ServiceOption> services,List<AreaOption> locations) {}
    public record ServiceOption(UUID id,String name,String categorySlug) {}
    public record AreaOption(UUID id,String name,String parentName) {}
    public record RegionalPriceRequest(UUID serviceId, UUID locationId, PricingAdjustmentMode mode,
            BigDecimal value, LocalDate effectiveFrom, String reason) {}
    public record QuotationRow(UUID id, String reference, String bookingReference, UUID providerId, String providerName,
            String customerName, BigDecimal amount, QuotationStatus status, Instant submittedAt,
            boolean delayed, boolean unusualPrice, boolean disputed) {}
    public record ServiceAreaRow(UUID locationId, String locationName, String parentName, String coverageStatus,
            long availableProviders, long bookingDemand, boolean unserved) {}
    public record ScheduleSlot(DayOfWeek day, LocalTime start, LocalTime end, LocalTime breakStart, LocalTime breakEnd, boolean active) {}
    public record ProviderSchedule(UUID providerId, String providerName, boolean available, List<ScheduleSlot> weeklySchedule,
            List<LocalDate> blockedDates, long upcomingBookings, long possibleConflicts, long overdueAppointments) {}
    public record EscalationRequest(String reason) {}
}
