package com.bashabondhu.admin.api;

import java.math.BigDecimal;
import java.util.List;

public record AdminOverviewView(UserMetrics users, BookingMetrics bookings,
                                FinancialMetrics finances, PlatformMetrics platform,
                                ChartMetrics charts) {
    public record UserMetrics(long customers, long providers, long activeProviders, long pendingProviders,
                              long suspendedProviders, long managers, long regionalOperators,
                              long supportAgents, long activeAccounts, long inactiveAccounts,
                              long suspendedAccounts, long pendingVerificationAccounts) {}
    public record BookingMetrics(Long total, Long pending, Long confirmed, Long active,
                                 Long completed, Long cancelled, Long disputed) {}
    public record FinancialMetrics(BigDecimal totalBookingValue, BigDecimal completedServiceValue,
                                   BigDecimal platformCommission, BigDecimal providerEarnings,
                                   BigDecimal totalRefunds, BigDecimal pendingPayouts,
                                   BigDecimal completedPayouts) {}
    public record PlatformMetrics(Long activeCategories, long activeServices, Long activeLocations,
                                  Long totalSupportTickets, Long openDisputes, BigDecimal averageRating) {}
    public record ChartPoint(String label, BigDecimal value) {}
    public record ChartMetrics(List<ChartPoint> monthlyBookings, List<ChartPoint> monthlyRevenue,
                               List<ChartPoint> registrations, List<ChartPoint> categoryPopularity,
                               List<ChartPoint> divisionDemand, List<ChartPoint> providerPerformance,
                               List<ChartPoint> customerSatisfaction, List<ChartPoint> paymentMethods) {}
}
