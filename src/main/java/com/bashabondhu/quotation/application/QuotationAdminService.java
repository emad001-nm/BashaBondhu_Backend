package com.bashabondhu.quotation.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.quotation.api.QuotationAdminDtos.*;
import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationPolicy;
import com.bashabondhu.quotation.domain.QuotationStatus;
import com.bashabondhu.quotation.domain.QuotationStatusHistory;
import com.bashabondhu.quotation.persistence.QuotationPolicyRepository;
import com.bashabondhu.quotation.persistence.QuotationRepository;
import com.bashabondhu.quotation.persistence.QuotationStatusHistoryRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuotationAdminService {
    private final QuotationRepository quotes;
    private final QuotationPolicyRepository policies;
    private final QuotationStatusHistoryRepository history;
    private final UserAccountRepository users;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final ServicePricingVersionRepository pricing;
    private final AdminAuditRepository audits;
    private final BookingRepository bookings;

    public QuotationAdminService(QuotationRepository quotes, QuotationPolicyRepository policies,
            QuotationStatusHistoryRepository history, UserAccountRepository users, ServiceOfferingRepository services,
            LocationRepository locations, ServicePricingVersionRepository pricing, AdminAuditRepository audits,
            BookingRepository bookings) {
        this.quotes = quotes; this.policies = policies; this.history = history; this.users = users;
        this.services = services; this.locations = locations; this.pricing = pricing; this.audits = audits; this.bookings = bookings;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        long submitted = quotes.countByStatus(QuotationStatus.SUBMITTED) + quotes.countByStatus(QuotationStatus.SENT);
        long accepted = quotes.countByStatus(QuotationStatus.ACCEPTED);
        long rejected = quotes.countByStatus(QuotationStatus.REJECTED) + quotes.countByStatus(QuotationStatus.DECLINED);
        long expiredSubmitted = quotes.countByStatusAndValidUntilBefore(QuotationStatus.SUBMITTED, Instant.now())
                + quotes.countByStatusAndValidUntilBefore(QuotationStatus.SENT, Instant.now());
        long expired = quotes.countByStatus(QuotationStatus.EXPIRED) + expiredSubmitted;
        long awaiting = Math.max(0, submitted - expiredSubmitted);
        long decided = accepted + rejected + expired;
        QuotationPolicy current = policy();
        long suspicious = quotes.countSuspicious(LocalDate.now(), current.getSuspiciousDeviationPercent());
        return new Summary(quotes.count(), awaiting, accepted, rejected, expired,
                quotes.count((root, cq, cb) -> cb.isNotNull(root.get("complaintSummary"))),
                decided == 0 ? 0 : accepted * 100.0 / decided, suspicious);
    }

    @Transactional(readOnly = true)
    public Page<View> list(String query, QuotationStatus status, boolean expiredOnly, boolean complaintsOnly,
            boolean suspiciousOnly, Pageable pageable) {
        String term = query == null ? "" : query.trim().toLowerCase();
        Instant now = Instant.now();
        Specification<Quotation> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!term.isBlank()) {
                Predicate byReference = cb.like(cb.lower(root.get("reference")), "%" + term + "%");
                var bookingReference = cq.subquery(String.class);
                var bookingRoot = bookingReference.from(Booking.class);
                bookingReference.select(bookingRoot.get("bookingReference"))
                        .where(cb.equal(bookingRoot.get("id"), root.get("bookingId")));
                Predicate byBookingReference = cb.like(cb.lower(bookingReference), "%" + term + "%");
                try { predicates.add(cb.or(byReference, byBookingReference, cb.equal(root.get("bookingId"), UUID.fromString(term)))); }
                catch (IllegalArgumentException ignored) { predicates.add(cb.or(byReference, byBookingReference)); }
            }
            if (status != null) {
                if (status == QuotationStatus.SUBMITTED) predicates.add(cb.or(cb.equal(root.get("status"), status), cb.equal(root.get("status"), QuotationStatus.SENT)));
                else if (status == QuotationStatus.REJECTED) predicates.add(cb.or(cb.equal(root.get("status"), status), cb.equal(root.get("status"), QuotationStatus.DECLINED)));
                else if (status == QuotationStatus.EXPIRED) predicates.add(cb.or(cb.equal(root.get("status"), status),
                        cb.and(cb.or(cb.equal(root.get("status"), QuotationStatus.SUBMITTED), cb.equal(root.get("status"), QuotationStatus.SENT)), cb.lessThan(root.get("validUntil"), now))));
                else predicates.add(cb.equal(root.get("status"), status));
            }
            if (expiredOnly) predicates.add(cb.and(cb.or(cb.equal(root.get("status"), QuotationStatus.SUBMITTED), cb.equal(root.get("status"), QuotationStatus.SENT)), cb.lessThan(root.get("validUntil"), now)));
            if (complaintsOnly) predicates.add(cb.isNotNull(root.get("complaintSummary")));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        QuotationPolicy current = policy();
        if (!suspiciousOnly) return quotes.findAll(spec, pageable).map(q -> view(q, current));
        List<View> flagged = quotes.findAll(spec, Pageable.unpaged()).stream().map(q -> view(q, current)).filter(View::suspicious).toList();
        int start = (int) Math.min(pageable.getOffset(), flagged.size());
        int end = Math.min(start + pageable.getPageSize(), flagged.size());
        return new PageImpl<>(flagged.subList(start, end), pageable, flagged.size());
    }

    @Transactional(readOnly = true)
    public View detail(UUID id) { return view(quotes.findById(id).orElseThrow(() -> new NotFoundException("Quotation not found.")), policy()); }

    @Transactional(readOnly = true)
    public Policy policyView() { return policyView(policy()); }

    @Transactional
    public Policy updatePolicy(UUID actor, PolicyUpdate request, String remote) {
        QuotationPolicy p = policies.findById(1).orElseGet(() -> policies.save(new QuotationPolicy(7, 100, true, actor)));
        String before = p.getValidityDays() + " days; " + p.getSuspiciousDeviationPercent() + "%";
        p.update(request.validityDays(), request.suspiciousDeviationPercent(), request.requirePriceBreakdown(), actor);
        audits.save(new AdminAuditRecord(actor, "QUOTATION_POLICY_UPDATED", "QUOTATION_POLICY", "1", before,
                request.validityDays() + " days; " + request.suspiciousDeviationPercent() + "%; reason=" + request.reason().trim(), remote));
        return policyView(p);
    }

    @Transactional
    public View updateStatus(UUID actor, UUID id, StatusUpdate request, String remote) {
        Quotation quotation = quotes.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Quotation not found."));
        QuotationStatus previous = canonical(quotation.getStatus());
        QuotationStatus next = request.status();
        if (previous == next) throw new IllegalArgumentException("Quotation already has this status.");
        if (previous != QuotationStatus.SUBMITTED || (next != QuotationStatus.REJECTED && next != QuotationStatus.WITHDRAWN))
            throw new IllegalArgumentException("Admin may only reject or withdraw a submitted quotation with a reason. Customer acceptance is not an admin override.");
        quotation.changeStatus(next);
        history.save(new QuotationStatusHistory(id, previous, next, request.reason().trim(), actor));
        audits.save(new AdminAuditRecord(actor, "QUOTATION_STATUS_OVERRIDDEN", "QUOTATION", quotation.getReference(),
                previous.name(), next.name() + "; reason=" + request.reason().trim(), remote));
        return view(quotation, policy());
    }

    @Transactional(readOnly = true)
    public List<History> history(UUID id) {
        if (!quotes.existsById(id)) throw new NotFoundException("Quotation not found.");
        return history.findByQuotationIdOrderByOccurredAtDesc(id).stream()
                .map(h -> new History(h.getId(), h.getPreviousStatus(), h.getNewStatus(), h.getReason(), h.getChangedBy(), h.getOccurredAt())).toList();
    }

    private View view(Quotation q, QuotationPolicy policy) {
        var customer = users.findById(q.getCustomerId()).orElse(null);
        var provider = users.findById(q.getProviderId()).orElse(null);
        var service = services.findById(q.getServiceId()).orElse(null);
        var location = q.getLocationId() == null ? null : locations.findById(q.getLocationId()).orElse(null);
        var booking = q.getBookingId() == null ? null : bookings.findById(q.getBookingId()).map(value -> value.getBookingReference()).orElse(null);
        var baseline = pricing.findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(q.getServiceId(), LocalDate.now());
        boolean suspicious = baseline.isPresent() && baseline.get().getDefaultPrice().signum() > 0
                && q.getAmount().subtract(baseline.get().getDefaultPrice()).abs().multiply(java.math.BigDecimal.valueOf(100))
                .divide(baseline.get().getDefaultPrice(), RoundingMode.HALF_UP)
                .compareTo(java.math.BigDecimal.valueOf(policy.getSuspiciousDeviationPercent())) > 0;
        boolean expired = (q.getStatus() == QuotationStatus.SUBMITTED || q.getStatus() == QuotationStatus.SENT)
                && q.getValidUntil() != null && q.getValidUntil().isBefore(Instant.now());
        return new View(q.getId(), q.getReference(), q.getBookingId(), booking, q.getCustomerId(),
                customer == null ? null : customer.getFullName(), customer == null ? null : customer.getEmail(),
                q.getProviderId(), provider == null ? null : provider.getFullName(), q.getServiceId(),
                service == null ? null : service.getName(), q.getLocationId(), location == null ? null : location.getName(),
                q.getLaborCost(), q.getMaterialCost(), q.getAdditionalCharges(), q.getAmount(), q.getWorkDescription(),
                q.getEstimatedDurationMinutes(), q.getTermsAndConditions(), expired ? QuotationStatus.EXPIRED : canonical(q.getStatus()),
                q.getValidUntil(), expired, suspicious,
                suspicious ? "Quote differs from the current service baseline by more than the configured threshold." : null,
                q.getComplaintSummary(), q.getSubmittedAt(), q.getUpdatedAt());
    }

    private QuotationStatus canonical(QuotationStatus status) {
        if (status == QuotationStatus.SENT) return QuotationStatus.SUBMITTED;
        if (status == QuotationStatus.DECLINED) return QuotationStatus.REJECTED;
        return status;
    }
    private QuotationPolicy policy() { return policies.findById(1).orElseGet(() -> new QuotationPolicy(7, 100, true, new UUID(0, 0))); }
    private Policy policyView(QuotationPolicy p) { return new Policy(p.getValidityDays(), p.getSuspiciousDeviationPercent(), p.isRequirePriceBreakdown(), p.getUpdatedBy(), p.getUpdatedAt()); }
}
