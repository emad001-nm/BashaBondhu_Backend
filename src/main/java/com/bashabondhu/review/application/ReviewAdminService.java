package com.bashabondhu.review.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.review.api.ReviewAdminDtos.*;
import com.bashabondhu.review.domain.*;
import com.bashabondhu.review.persistence.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class ReviewAdminService {
    private final CustomerReviewRepository reviews;
    private final ProviderReviewResponseRepository responses;
    private final ReviewReportRepository reports;
    private final ReviewModerationHistoryRepository history;
    private final ReviewAdminNoteRepository notes;
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final ServiceOfferingRepository services;
    private final AdminAuditRepository audits;

    public ReviewAdminService(CustomerReviewRepository reviews, ProviderReviewResponseRepository responses,
            ReviewReportRepository reports, ReviewModerationHistoryRepository history,
            ReviewAdminNoteRepository notes, UserAccountRepository users, BookingRepository bookings,
            ServiceOfferingRepository services, AdminAuditRepository audits) {
        this.reviews = reviews; this.responses = responses; this.reports = reports;
        this.history = history; this.notes = notes; this.users = users;
        this.bookings = bookings; this.services = services; this.audits = audits;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        Instant since = Instant.now().minusSeconds(86400);
        return new Summary(reviews.count(), reviews.countByVisibility(ReviewVisibility.PUBLISHED),
                reviews.countByVisibility(ReviewVisibility.HIDDEN),
                reports.countByStatus(ReviewReportStatus.OPEN) + reports.countByStatus(ReviewReportStatus.UNDER_REVIEW),
                responses.countByStatus(ProviderResponseStatus.PENDING_REVIEW),
                reviews.countBurstFlagged(since, 4));
    }

    @Transactional(readOnly = true)
    public Page<View> list(String query, ReviewVisibility visibility, Integer rating,
                           boolean reportedOnly, boolean suspiciousOnly, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        Set<UUID> userIds = matchingUserIds(q);
        Page<CustomerReview> page = reviews.search(q, userIds, visibility, rating, reportedOnly, suspiciousOnly, pageable);
        List<CustomerReview> rows = page.getContent();
        if (rows.isEmpty()) return new PageImpl<>(List.of(), pageable, page.getTotalElements());

        Set<UUID> reviewIds = new HashSet<>(), userKeys = new HashSet<>(), bookingKeys = new HashSet<>(), serviceKeys = new HashSet<>();
        Instant now = Instant.now(), since = now.minusSeconds(86400);
        for (CustomerReview row : rows) {
            reviewIds.add(row.getId()); userKeys.add(row.getCustomerId()); userKeys.add(row.getProviderId());
            bookingKeys.add(row.getBookingId()); serviceKeys.add(row.getServiceId());
        }
        Map<UUID, UserAccount> userMap = indexById(users.findAllById(userKeys), UserAccount::getId);
        Map<UUID, Booking> bookingMap = indexById(bookings.findAllById(bookingKeys), Booking::getId);
        Map<UUID, ServiceOffering> serviceMap = indexById(services.findAllById(serviceKeys), ServiceOffering::getId);
        Map<UUID, ProviderReviewResponse> responseMap = new HashMap<>();
        responses.findByReviewIdIn(reviewIds).forEach(response -> responseMap.put(response.getReviewId(), response));
        Map<UUID, long[]> reportCounts = new HashMap<>();
        reports.findByReviewIdIn(reviewIds).forEach(report -> {
            long[] counts = reportCounts.computeIfAbsent(report.getReviewId(), ignored -> new long[2]);
            counts[0]++;
            if (report.getStatus() == ReviewReportStatus.OPEN || report.getStatus() == ReviewReportStatus.UNDER_REVIEW) counts[1]++;
        });
        Set<UUID> burstCustomers = new HashSet<>(reviews.burstCustomerIds(since, 4));
        List<View> result = rows.stream().map(row -> {
            UserAccount customer = userMap.get(row.getCustomerId()), provider = userMap.get(row.getProviderId());
            Booking booking = bookingMap.get(row.getBookingId()); ServiceOffering service = serviceMap.get(row.getServiceId());
            long[] counts = reportCounts.getOrDefault(row.getId(), new long[2]);
            boolean pattern = !row.getCreatedAt().isBefore(since) && burstCustomers.contains(row.getCustomerId());
            ProviderReviewResponse response = responseMap.get(row.getId());
            return new View(row.getId(), row.getBookingId(), booking == null ? null : booking.getBookingReference(),
                    row.getCustomerId(), customer == null ? null : customer.getFullName(), customer == null ? null : customer.getEmail(),
                    row.getProviderId(), provider == null ? null : provider.getFullName(), row.getServiceId(),
                    service == null ? null : service.getName(), row.getRating(), row.getBody(), row.getVisibility(),
                    row.getModerationReason(), row.getPolicyReference(), counts[0], counts[1], pattern,
                    pattern ? "This customer has submitted at least four reviews in the last 24 hours." : null,
                    response == null ? null : responseView(response), row.getCreatedAt(), row.getUpdatedAt());
        }).toList();
        return new PageImpl<>(result, pageable, page.getTotalElements());
    }

    private static <T> Map<UUID, T> indexById(Iterable<T> values, java.util.function.Function<T, UUID> id) {
        Map<UUID, T> indexed = new HashMap<>();
        values.forEach(value -> indexed.put(id.apply(value), value));
        return indexed;
    }

    @Transactional(readOnly = true)
    public Detail detail(UUID id) {
        CustomerReview review = requireReview(id);
        List<Report> reportViews = reports.findByReviewIdOrderByCreatedAtDesc(id).stream().map(this::reportView).toList();
        List<History> events = history.findByReviewIdOrderByOccurredAtDesc(id).stream()
                .map(h -> new History(h.getId(), h.getTargetType(), h.getTargetId(), h.getPreviousStatus(),
                        h.getNewStatus(), h.getPolicyReference(), h.getReason(), h.getChangedBy(), h.getOccurredAt())).toList();
        List<Note> noteViews = notes.findByReviewIdOrderByCreatedAtDesc(id).stream()
                .map(n -> new Note(n.getId(), n.getNoteType(), n.getNote(), n.getCreatedBy(), n.getCreatedAt())).toList();
        return new Detail(view(review), reportViews, events, noteViews);
    }

    @Transactional
    public View moderateReview(UUID actor, UUID id, ReviewDecision request, String remote) {
        CustomerReview review = requireReview(id);
        if (review.getVisibility() == request.visibility())
            throw new ConflictException("Review already has this visibility.");
        String previous = review.getVisibility().name(), reason = request.reason().trim(), policy = request.policyReference().trim();
        review.moderate(request.visibility(), reason, policy);
        review = reviews.save(review);
        history.save(new ReviewModerationHistory(id, "REVIEW", id, previous, request.visibility().name(), policy, reason, actor));
        audits.save(new AdminAuditRecord(actor,
                request.visibility() == ReviewVisibility.HIDDEN ? "REVIEW_HIDDEN" : "REVIEW_RESTORED",
                "REVIEW", id.toString(), previous,
                request.visibility().name() + "; policy=" + policy + "; reason=" + reason, remote));
        return view(review);
    }

    @Transactional
    public ProviderResponse moderateResponse(UUID actor, UUID responseId, ResponseDecision request, String remote) {
        ProviderReviewResponse response = responses.findById(responseId)
                .orElseThrow(() -> new NotFoundException("Provider response not found."));
        ProviderResponseStatus previous = response.getStatus(), next = request.status();
        boolean allowed = (previous == ProviderResponseStatus.PENDING_REVIEW
                && (next == ProviderResponseStatus.APPROVED || next == ProviderResponseStatus.HIDDEN))
                || (previous == ProviderResponseStatus.APPROVED && next == ProviderResponseStatus.HIDDEN)
                || (previous == ProviderResponseStatus.HIDDEN && next == ProviderResponseStatus.APPROVED);
        if (!allowed) throw new ConflictException("This provider response decision is not allowed.");
        String reason = request.reason().trim(), policy = request.policyReference().trim();
        response.moderate(next, reason);
        response = responses.save(response);
        history.save(new ReviewModerationHistory(response.getReviewId(), "PROVIDER_RESPONSE", responseId,
                previous.name(), next.name(), policy, reason, actor));
        audits.save(new AdminAuditRecord(actor, "PROVIDER_REVIEW_RESPONSE_MODERATED", "REVIEW",
                response.getReviewId().toString(), previous.name(),
                next.name() + "; policy=" + policy + "; reason=" + reason, remote));
        return responseView(response);
    }

    @Transactional
    public Report moderateReport(UUID actor, UUID reportId, ReportDecision request, String remote) {
        ReviewReport report = reports.findById(reportId)
                .orElseThrow(() -> new NotFoundException("Review report not found."));
        ReviewReportStatus previous = report.getStatus(), next = request.status();
        boolean allowed = (previous == ReviewReportStatus.OPEN
                && (next == ReviewReportStatus.UNDER_REVIEW || next == ReviewReportStatus.REJECTED))
                || (previous == ReviewReportStatus.UNDER_REVIEW
                && (next == ReviewReportStatus.RESOLVED || next == ReviewReportStatus.REJECTED));
        if (!allowed) throw new ConflictException("This report decision is not allowed.");
        String reason = request.reason().trim();
        report.moderate(next, reason, actor);
        report = reports.save(report);
        history.save(new ReviewModerationHistory(report.getReviewId(), "REPORT", reportId,
                previous.name(), next.name(), null, reason, actor));
        audits.save(new AdminAuditRecord(actor, "REVIEW_REPORT_DECIDED", "REVIEW",
                report.getReviewId().toString(), previous.name(), next.name() + "; reason=" + reason, remote));
        return reportView(report);
    }

    @Transactional
    public Note addNote(UUID actor, UUID id, AdminNote request, String remote) {
        requireReview(id);
        String text = request.note().trim();
        ReviewAdminNote note = notes.save(new ReviewAdminNote(id, request.type(), text, actor));
        audits.save(new AdminAuditRecord(actor, "REVIEW_ADMIN_NOTE_ADDED", "REVIEW",
                id.toString(), null, request.type() + "; " + text, remote));
        return new Note(note.getId(), note.getNoteType(), note.getNote(), note.getCreatedBy(), note.getCreatedAt());
    }

    private Set<UUID> matchingUserIds(String query) { return users.findMatchingIds(null, query, 500); }
    private CustomerReview requireReview(UUID id) {
        return reviews.findById(id).orElseThrow(() -> new NotFoundException("Review not found."));
    }
    private View view(CustomerReview review) {
        UserAccount customer = users.findById(review.getCustomerId()).orElse(null);
        UserAccount provider = users.findById(review.getProviderId()).orElse(null);
        Booking booking = bookings.findById(review.getBookingId()).orElse(null);
        ServiceOffering service = services.findById(review.getServiceId()).orElse(null);
        long open = reports.countByReviewIdAndStatusIn(review.getId(),
                List.of(ReviewReportStatus.OPEN, ReviewReportStatus.UNDER_REVIEW));
        ProviderReviewResponse response = responses.findByReviewId(review.getId()).orElse(null);
        Instant now = Instant.now(), since = now.minusSeconds(86400);
        boolean pattern = review.getCreatedAt().isAfter(since)
                && reviews.countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        review.getCustomerId(), since, now) >= 4;
        return new View(review.getId(), review.getBookingId(), booking == null ? null : booking.getBookingReference(),
                review.getCustomerId(), customer == null ? null : customer.getFullName(),
                customer == null ? null : customer.getEmail(), review.getProviderId(),
                provider == null ? null : provider.getFullName(), review.getServiceId(),
                service == null ? null : service.getName(), review.getRating(), review.getBody(),
                review.getVisibility(), review.getModerationReason(), review.getPolicyReference(),
                reports.countByReviewId(review.getId()), open, pattern,
                pattern ? "This customer has submitted at least four reviews in the last 24 hours." : null,
                response == null ? null : responseView(response), review.getCreatedAt(), review.getUpdatedAt());
    }
    private ProviderResponse responseView(ProviderReviewResponse response) {
        return new ProviderResponse(response.getId(), response.getBody(), response.getStatus(),
                response.getModerationReason(), response.getCreatedAt());
    }
    private Report reportView(ReviewReport report) {
        String name = users.findById(report.getReportedBy()).map(UserAccount::getFullName).orElse(null);
        return new Report(report.getId(), report.getReviewId(), report.getReportedBy(), name,
                report.getCategory(), report.getReason(), report.getStatus(), report.getResolutionNote(),
                report.getReviewedBy(), report.getCreatedAt(), report.getUpdatedAt());
    }
}
