package com.bashabondhu.review.api;

import com.bashabondhu.review.domain.*;
import com.bashabondhu.review.persistence.*;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/provider/reviews")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderReviewController {
    private final CustomerReviewRepository reviews;
    private final ProviderReviewResponseRepository responses;
    private final ReviewReportRepository reports;
    private final UserAccountRepository users;
    private final ServiceOfferingRepository services;

    public ProviderReviewController(CustomerReviewRepository reviews, ProviderReviewResponseRepository responses,
                                    ReviewReportRepository reports, UserAccountRepository users,
                                    ServiceOfferingRepository services) {
        this.reviews = reviews; this.responses = responses; this.reports = reports; this.users = users; this.services = services;
    }

    @GetMapping
    public ReviewSummary mine(@AuthenticationPrincipal UUID providerId) {
        List<CustomerReview> visible = reviews.findByProviderIdAndVisibility(providerId, ReviewVisibility.PUBLISHED);
        Map<Integer, Long> breakdown = new LinkedHashMap<>();
        for (int rating = 5; rating >= 1; rating--) {
            final int score = rating;
            breakdown.put(rating, visible.stream().filter(review -> review.getRating() == score).count());
        }
        double average = visible.stream().mapToInt(CustomerReview::getRating).average().orElse(0);
        List<Review> rows = visible.stream().sorted(Comparator.comparing(CustomerReview::getCreatedAt).reversed())
                .map(review -> {
                    ProviderReviewResponse response = responses.findByReviewId(review.getId()).orElse(null);
                    var customer = users.findById(review.getCustomerId()).orElse(null);
                    var service = services.findById(review.getServiceId()).orElse(null);
                    return new Review(review.getId(), review.getBookingId(), customer == null ? "Customer" : customer.getFullName(),
                            service == null ? "Home service" : service.getName(), review.getRating(), review.getBody(),
                            response == null ? null : response.getBody(), response == null ? null : response.getStatus().name(), review.getCreatedAt());
                }).toList();
        return new ReviewSummary(visible.size(), average, breakdown, rows);
    }

    @PostMapping("/{reviewId}/reply")
    public Review reply(@AuthenticationPrincipal UUID providerId, @PathVariable UUID reviewId,
                        @Valid @RequestBody ReplyRequest request) {
        CustomerReview review = reviews.findById(reviewId).filter(row -> row.getProviderId().equals(providerId)
                && row.getVisibility() == ReviewVisibility.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Review not found."));
        if (responses.findByReviewId(review.getId()).isPresent())
            throw new ConflictException("A response has already been submitted for this review.");
        ProviderReviewResponse response = responses.save(new ProviderReviewResponse(review.getId(), providerId, request.body()));
        return new Review(review.getId(), review.getBookingId(), null, null, review.getRating(), review.getBody(),
                response.getBody(), response.getStatus().name(), review.getCreatedAt());
    }

    @PostMapping("/{reviewId}/reports")
    public Report report(@AuthenticationPrincipal UUID providerId, @PathVariable UUID reviewId,
                         @Valid @RequestBody ReportRequest request) {
        CustomerReview review = reviews.findById(reviewId).filter(row -> row.getProviderId().equals(providerId))
                .orElseThrow(() -> new NotFoundException("Review not found."));
        ReviewReport report = reports.save(new ReviewReport(review.getId(), providerId, request.category(), request.reason()));
        return new Report(report.getId(), report.getStatus().name(), report.getCreatedAt());
    }

    public record ReplyRequest(@NotBlank @Size(max = 2000) String body) {}
    public record ReportRequest(@NotBlank @Size(max = 80) String category, @NotBlank @Size(max = 1000) String reason) {}
    public record Report(UUID id, String status, java.time.Instant createdAt) {}
    public record Review(UUID id, UUID bookingId, String customerName, String serviceName, int rating, String body,
                         String providerResponse, String responseStatus, java.time.Instant createdAt) {}
    public record ReviewSummary(long total, double averageRating, Map<Integer, Long> ratingBreakdown, List<Review> reviews) {}
}
