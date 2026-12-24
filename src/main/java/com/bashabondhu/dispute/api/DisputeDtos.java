package com.bashabondhu.dispute.api;
import com.bashabondhu.dispute.domain.*;import com.bashabondhu.booking.domain.BookingStatus;import com.bashabondhu.payment.domain.PaymentStatus;import jakarta.validation.constraints.*;import java.math.BigDecimal;import java.time.Instant;import java.util.List;import java.util.UUID;
public final class DisputeDtos{private DisputeDtos(){}
 public record Summary(long total,long open,long underReview,long awaitingEvidence,long resolved,long refundAuthorizations){}
 public record View(UUID id,String caseReference,DisputeKind kind,UUID bookingId,String bookingReference,UUID openedBy,String openedByName,UUID customerId,String customerName,UUID providerId,String providerName,String category,String description,DisputeStatus status,UUID assignedHandlerId,String assignedHandlerName,DisputeDecision finalDecision,String decisionReason,boolean refundAuthorized,BigDecimal authorizedRefundAmount,String currency,long evidenceCount,Instant createdAt,Instant updatedAt){}
 public record BookingContext(UUID id,String reference,BookingStatus status,Instant scheduledAt,BigDecimal value,String currency,String cancellationReason,String disputeSummary){}
 public record PaymentContext(UUID id,String transactionId,BigDecimal amount,String currency,String method,String gateway,String gatewayReference,PaymentStatus status,String failureReason,Instant createdAt){}
 public record Evidence(UUID id,UUID uploadedBy,String submittedBy,String filename,String contentType,long sizeBytes,Instant uploadedAt){}
 public record History(UUID id,String eventType,String previousValue,String newValue,String reason,UUID actorId,Instant occurredAt){}
 public record RefundAuthorization(UUID id,UUID paymentId,BigDecimal amount,String currency,String reason,UUID authorizedBy,Instant authorizedAt){}
 public record BookingEvent(UUID id,String previousStatus,String newStatus,String reason,UUID changedBy,String source,Instant occurredAt){}
 public record Detail(View dispute,BookingContext booking,List<BookingEvent> bookingHistory,List<PaymentContext> payments,List<Evidence> evidence,List<History> history,RefundAuthorization refundAuthorization){}
 public record CreateCase(@NotNull DisputeKind kind,@NotNull UUID bookingId,@NotBlank @Size(max=80)String category,@NotBlank @Size(max=2000)String description){}
 public record AssignHandler(@NotNull UUID handlerId,@NotBlank @Size(max=500)String reason){}
 public record StatusChange(@NotNull DisputeStatus status,@NotBlank @Size(max=500)String reason){}
 public record FinalDecision(@NotNull DisputeDecision decision,@NotBlank @Size(max=1500)String reason,boolean authorizeRefund,UUID paymentId,@DecimalMin("0.01") BigDecimal refundAmount,@Pattern(regexp="[A-Z]{3}")String currency){}
 public record EvidenceUpload(@NotBlank @Size(max=180)String filename,@NotBlank String contentType,@Min(1)@Max(10485760)long sizeBytes){}
 public record UploadUrl(UUID evidenceId,String url,int expiresInSeconds){}
}
