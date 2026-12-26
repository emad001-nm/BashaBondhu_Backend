package com.bashabondhu.workspace.service_manager;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ServiceManagerControlViews {
    private ServiceManagerControlViews() {}
    public record ComplaintRow(UUID id, String reference, String bookingReference, String category,
            String status, UUID handlerId, String handlerName, Instant openedAt, String summary) {}
    public record SupportAgentOption(UUID id, String name, String email) {}
    public record RefundRow(UUID id, String reference, String bookingReference, String status,
            BigDecimal amount, String currency, String reason, String disputeReference,
            String resolutionSummary, List<RefundEvidenceRow> evidence, Instant requestedAt) {}
    public record RefundEvidenceRow(UUID id,String filename,String contentType,Instant uploadedAt) {}
    public record ProviderPerformance(UUID providerId, String name, long completedJobs,
            double cancellationPercent, double averageRating, long openComplaints,
            Integer averageResponseMinutes, int completedJobsRank) {}
    public record RevenueSummary(String currency, BigDecimal bookingValue, BigDecimal completedServiceValue,
            BigDecimal commissionRevenue, BigDecimal refunds, BigDecimal paidOut,
            List<MonthlyRevenue> monthly) {}
    public record MonthlyRevenue(String month, BigDecimal completedServiceValue, BigDecimal commissionRevenue) {}
    public record PromotionRow(UUID id, String code, String name, String discountType,
            BigDecimal discountAmount, LocalDate startsOn, LocalDate expiresOn, boolean active,
            List<String> services, List<String> locations, String usageNote) {}
}
