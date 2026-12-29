package com.bashabondhu.review.api;

import com.bashabondhu.review.application.ReviewAdminService;
import com.bashabondhu.review.api.ReviewAdminDtos.*;
import com.bashabondhu.review.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;

@Validated
@RestController
@RequestMapping("/api/v1/admin/reviews")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_REVIEW_MANAGE')")
public class AdminReviewController {
    private final ReviewAdminService reviews;

    public AdminReviewController(ReviewAdminService reviews) { this.reviews = reviews; }

    @GetMapping("/summary")
    public Summary summary() { return reviews.summary(); }

    @GetMapping
    public Page<View> list(@RequestParam(required = false) String query,
            @RequestParam(required = false) ReviewVisibility visibility,
            @RequestParam(required = false) @Min(1) @Max(5) Integer rating,
            @RequestParam(defaultValue = "false") boolean reportedOnly,
            @RequestParam(defaultValue = "false") boolean suspiciousOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return reviews.list(query, visibility, rating, reportedOnly, suspiciousOnly,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"))));
    }

    @GetMapping("/{id}")
    public Detail detail(@PathVariable UUID id) { return reviews.detail(id); }

    @PatchMapping("/{id}/decision")
    @CacheEvict(cacheNames = {"public-homepage-meta", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public View moderateReview(@AuthenticationPrincipal UUID actor, @PathVariable UUID id,
            @Valid @RequestBody ReviewDecision request, jakarta.servlet.http.HttpServletRequest http) {
        return reviews.moderateReview(actor, id, request, http.getRemoteAddr());
    }

    @PatchMapping("/responses/{responseId}/decision")
    @CacheEvict(cacheNames = {"public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public ProviderResponse moderateResponse(@AuthenticationPrincipal UUID actor, @PathVariable UUID responseId,
            @Valid @RequestBody ResponseDecision request, jakarta.servlet.http.HttpServletRequest http) {
        return reviews.moderateResponse(actor, responseId, request, http.getRemoteAddr());
    }

    @PatchMapping("/reports/{reportId}/decision")
    @CacheEvict(cacheNames = {"public-homepage-meta", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public Report moderateReport(@AuthenticationPrincipal UUID actor, @PathVariable UUID reportId,
            @Valid @RequestBody ReportDecision request, jakarta.servlet.http.HttpServletRequest http) {
        return reviews.moderateReport(actor, reportId, request, http.getRemoteAddr());
    }

    @PostMapping("/{id}/notes")
    public Note addNote(@AuthenticationPrincipal UUID actor, @PathVariable UUID id,
            @Valid @RequestBody AdminNote request, jakarta.servlet.http.HttpServletRequest http) {
        return reviews.addNote(actor, id, request, http.getRemoteAddr());
    }
}
