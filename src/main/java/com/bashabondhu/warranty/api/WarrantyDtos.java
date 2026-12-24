package com.bashabondhu.warranty.api;
import com.bashabondhu.warranty.domain.WarrantyClaimStatus;import jakarta.validation.constraints.*;import java.time.*;import java.util.UUID;
public final class WarrantyDtos{private WarrantyDtos(){}
 public record Summary(long activePolicies,long totalClaims,long submitted,long underReview,long approved,long rejected,double approvalRatePercent){}
 public record Policy(UUID id,UUID serviceId,String serviceName,String categorySlug,int durationDays,String terms,LocalDate effectiveFrom,boolean active,Instant createdAt,Instant updatedAt){}
 public record Claim(UUID id,String claimReference,UUID bookingId,String bookingReference,UUID customerId,String customerName,UUID providerId,String providerName,UUID serviceId,String serviceName,String categorySlug,String reason,WarrantyClaimStatus status,String decisionReason,Instant completedAt,int warrantyDurationDays,String warrantyTerms,Instant warrantyExpiresAt,Instant createdAt,Instant updatedAt){}
 public record PolicyRequest(@NotNull UUID serviceId,@Min(1)@Max(3650)int durationDays,@NotBlank @Size(max=3000)String terms,@NotNull LocalDate effectiveFrom,boolean active){}
 public record ClaimRequest(@NotNull UUID bookingId,@NotBlank @Size(max=2000)String reason){}
 public record ClaimDecision(@NotNull WarrantyClaimStatus status,@NotBlank @Size(max=1500)String reason){}
 public record ReviewStart(@NotBlank @Size(max=500)String reason){}
}
