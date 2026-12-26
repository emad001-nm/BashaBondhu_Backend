package com.bashabondhu.quotation.api;

import com.bashabondhu.quotation.domain.QuotationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class QuotationAdminDtos {
    private QuotationAdminDtos() {}

    public record Summary(long total, long awaitingResponse, long accepted, long rejected, long expired,
            long complaints, double acceptanceRate, long suspicious) {}

    public record View(UUID id, String reference, UUID bookingId, String bookingReference, UUID customerId,
            String customerName, String customerEmail, UUID providerId, String providerName, UUID serviceId,
            String serviceName, UUID locationId, String locationName, BigDecimal laborCost,
            BigDecimal materialCost, BigDecimal additionalCharges, BigDecimal amount, String workDescription,
            int estimatedDurationMinutes, String termsAndConditions, QuotationStatus status, Instant validUntil,
            boolean expired, boolean suspicious, String suspiciousReason, String complaintSummary,
            Instant submittedAt, Instant updatedAt) {}

    public record Policy(int validityDays, int suspiciousDeviationPercent, boolean requirePriceBreakdown,
            UUID updatedBy, Instant updatedAt) {}
    public record PolicyUpdate(@Min(1) @Max(90) int validityDays, @Min(10) @Max(500) int suspiciousDeviationPercent,
            boolean requirePriceBreakdown, @NotBlank @Size(max = 500) String reason) {}
    public record StatusUpdate(@NotNull QuotationStatus status, @NotBlank @Size(max = 500) String reason) {}
    public record History(UUID id, QuotationStatus previousStatus, QuotationStatus newStatus, String reason,
            UUID changedBy, Instant occurredAt) {}

    public record DraftRequest(@NotNull UUID bookingId,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal laborCost,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal materialCost,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal additionalCharges,
            @NotBlank @Size(max = 2000) String workDescription,
            @Min(1) @Max(525600) int estimatedDurationMinutes,
            @NotBlank @Size(max = 3000) String termsAndConditions) {}
    public record DraftEditRequest(
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal laborCost,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal materialCost,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal additionalCharges,
            @NotBlank @Size(max = 2000) String workDescription,
            @Min(1) @Max(525600) int estimatedDurationMinutes,
            @NotBlank @Size(max = 3000) String termsAndConditions) {}
    public record SubmitRequest(@Min(1) @Max(90) Integer validityDays) {}
    public record CustomerDecision(@NotNull QuotationStatus status, @Size(max = 500) String reason) {}
    public record ParticipantView(UUID id, String reference, UUID bookingId, String bookingReference,
            UUID providerId, String providerName, BigDecimal laborCost, BigDecimal materialCost,
            BigDecimal additionalCharges, BigDecimal amount, String workDescription,
            int estimatedDurationMinutes, String termsAndConditions, QuotationStatus status,
            Instant validUntil, Instant submittedAt) {}
}
