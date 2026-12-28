package com.bashabondhu.warranty.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.BookingStatusHistory;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.warranty.api.WarrantyDtos.*;
import com.bashabondhu.warranty.domain.WarrantyClaim;
import com.bashabondhu.warranty.domain.WarrantyClaimStatus;
import com.bashabondhu.warranty.domain.WarrantyPolicy;
import com.bashabondhu.warranty.persistence.WarrantyClaimRepository;
import com.bashabondhu.warranty.persistence.WarrantyPolicyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class WarrantyManagementService {
    private final WarrantyPolicyRepository policies;
    private final WarrantyClaimRepository claims;
    private final ServiceOfferingRepository services;
    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository bookingHistory;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final MongoTemplate mongo;

    public WarrantyManagementService(WarrantyPolicyRepository policies,
                                     WarrantyClaimRepository claims,
                                     ServiceOfferingRepository services,
                                     BookingRepository bookings,
                                     BookingStatusHistoryRepository bookingHistory,
                                     UserAccountRepository users,
                                     AdminAuditRepository audits,
                                     MongoTemplate mongo) {
        this.policies = policies;
        this.claims = claims;
        this.services = services;
        this.bookings = bookings;
        this.bookingHistory = bookingHistory;
        this.users = users;
        this.audits = audits;
        this.mongo = mongo;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        long total = claims.count();
        long approved = claims.countByStatus(WarrantyClaimStatus.APPROVED);
        long decided = approved + claims.countByStatus(WarrantyClaimStatus.REJECTED);
        return new Summary(
                policies.countByActiveTrueAndEffectiveFromLessThanEqual(LocalDate.now()),
                total,
                claims.countByStatus(WarrantyClaimStatus.SUBMITTED),
                claims.countByStatus(WarrantyClaimStatus.UNDER_REVIEW),
                approved,
                claims.countByStatus(WarrantyClaimStatus.REJECTED),
                decided == 0 ? 0.0 : Math.round((double) approved * 10000 / decided) / 100.0);
    }

    @Transactional(readOnly = true)
    public List<Policy> listPolicies() {
        return policies.findAll(Sort.by(Sort.Order.asc("effectiveFrom"), Sort.Order.asc("createdAt")))
                .stream().map(this::policyView).toList();
    }

    @Transactional
    public Policy savePolicy(UUID actor, UUID id, PolicyRequest req, String remote) {
        ServiceOffering service = services.findById(req.serviceId())
                .orElseThrow(() -> new NotFoundException("Service not found."));
        if (req.effectiveFrom().isBefore(LocalDate.now()) && id == null)
            throw new ConflictException("A new warranty policy must start today or later.");
        WarrantyPolicy policy;
        if (id == null) {
            if (policies.findByServiceId(req.serviceId()).isPresent())
                throw new ConflictException("This service already has a warranty policy. Edit that policy instead.");
            policy = policies.save(new WarrantyPolicy(service.getId(), req.durationDays(), req.terms(),
                    req.effectiveFrom(), req.active(), actor));
        } else {
            policy = policies.findById(id).orElseThrow(() -> new NotFoundException("Warranty policy not found."));
            if (!policy.getServiceId().equals(req.serviceId()))
                throw new ConflictException("A warranty policy cannot be moved to another service.");
            String previous = policy.getDurationDays() + " days; active=" + policy.isActive()
                    + "; effective=" + policy.getEffectiveFrom() + "; terms=" + policy.getTerms();
            policy.update(req.durationDays(), req.terms(), req.effectiveFrom(), req.active());
            policy = policies.save(policy);
            audits.save(new AdminAuditRecord(actor, "WARRANTY_POLICY_UPDATED", "WARRANTY_POLICY",
                    policy.getId().toString(), previous,
                    req.durationDays() + " days; active=" + req.active()
                            + "; effective=" + req.effectiveFrom() + "; terms=" + req.terms(), remote));
            return policyView(policy);
        }
        audits.save(new AdminAuditRecord(actor, "WARRANTY_POLICY_CREATED", "WARRANTY_POLICY",
                policy.getId().toString(), null,
                service.getName() + "; " + req.durationDays() + " days; effective=" + req.effectiveFrom(), remote));
        return policyView(policy);
    }

    @Transactional(readOnly = true)
    public Page<Claim> listClaims(String query, WarrantyClaimStatus status, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        List<Criteria> filters = new ArrayList<>();
        if (!q.isBlank()) {
            String escaped = Pattern.quote(q);
            filters.add(new Criteria().orOperator(
                    Criteria.where("claim_reference").regex(escaped, "i"),
                    Criteria.where("reason").regex(escaped, "i")));
        }
        if (status != null) filters.add(Criteria.where("status").is(status));
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, WarrantyClaim.class);
        mongoQuery.with(pageable);
        List<WarrantyClaim> rows = mongo.find(mongoQuery, WarrantyClaim.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total).map(this::claimView);
    }

    @Transactional(readOnly = true)
    public Claim claim(UUID id) {
        return claimView(claims.findById(id).orElseThrow(() -> new NotFoundException("Warranty claim not found.")));
    }

    @Transactional
    public Claim reviewClaim(UUID actor, UUID id, String reason, String remote) {
        WarrantyClaim claim = claims.findById(id).orElseThrow(() -> new NotFoundException("Warranty claim not found."));
        if (claim.getStatus() != WarrantyClaimStatus.SUBMITTED)
            throw new ConflictException("Only a submitted claim can be moved into review.");
        claim.startReview(reason, actor);
        claim = claims.save(claim);
        audits.save(new AdminAuditRecord(actor, "WARRANTY_CLAIM_REVIEW_STARTED", "WARRANTY_CLAIM",
                claim.getClaimReference(), "SUBMITTED", "UNDER_REVIEW; " + reason.trim(), remote));
        return claimView(claim);
    }

    @Transactional
    public Claim decide(UUID actor, UUID id, ClaimDecision req, String remote) {
        WarrantyClaim claim = claims.findById(id).orElseThrow(() -> new NotFoundException("Warranty claim not found."));
        if (claim.getStatus() != WarrantyClaimStatus.SUBMITTED && claim.getStatus() != WarrantyClaimStatus.UNDER_REVIEW)
            throw new ConflictException("This warranty claim already has a final decision.");
        if (req.status() != WarrantyClaimStatus.APPROVED && req.status() != WarrantyClaimStatus.REJECTED)
            throw new ConflictException("A claim decision must approve or reject the request.");
        WarrantyClaimStatus previous = claim.getStatus();
        claim.decide(req.status(), req.reason(), actor);
        claim = claims.save(claim);
        audits.save(new AdminAuditRecord(actor,
                req.status() == WarrantyClaimStatus.APPROVED ? "WARRANTY_CLAIM_APPROVED" : "WARRANTY_CLAIM_REJECTED",
                "WARRANTY_CLAIM", claim.getClaimReference(), previous.name(),
                req.status().name() + "; " + req.reason().trim(), remote));
        return claimView(claim);
    }

    @Transactional
    public Claim openClaim(UUID actor, ClaimRequest req, String remote) {
        UserAccount customer = users.findById(actor).filter(u -> u.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> new ConflictException("Only a customer can file a warranty claim."));
        Booking booking = bookings.findById(req.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking not found."));
        if (!booking.getCustomerId().equals(customer.getId()))
            throw new ConflictException("This booking does not belong to the signed-in customer.");
        if (booking.getStatus() != BookingStatus.COMPLETED)
            throw new ConflictException("Warranty claims are available only for completed bookings.");
        WarrantyPolicy policy = policies.findByServiceIdAndActiveTrueAndEffectiveFromLessThanEqual(
                booking.getServiceId(), LocalDate.now())
                .orElseThrow(() -> new ConflictException("No active warranty policy applies to this service."));
        if (claims.existsByBookingIdAndCustomerId(booking.getId(), customer.getId()))
            throw new ConflictException("A warranty claim already exists for this booking.");
        Instant completedAt = bookingHistory.findByBookingIdOrderByOccurredAtDesc(booking.getId()).stream()
                .filter(h -> h.getNewStatus() == BookingStatus.COMPLETED)
                .map(BookingStatusHistory::getOccurredAt).findFirst()
                .orElseThrow(() -> new ConflictException("The booking has no recorded completion event."));
        Instant expires = completedAt.plus(Duration.ofDays(policy.getDurationDays()));
        if (Instant.now().isAfter(expires))
            throw new ConflictException("The warranty claim period has expired.");
        String ref = "WAR-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
        WarrantyClaim claim = claims.save(new WarrantyClaim(ref, booking.getId(), customer.getId(),
                booking.getProviderId(), booking.getServiceId(), req.reason(), policy.getDurationDays(), policy.getTerms()));
        audits.save(new AdminAuditRecord(actor, "WARRANTY_CLAIM_SUBMITTED", "WARRANTY_CLAIM",
                claim.getClaimReference(), null, booking.getBookingReference(), remote));
        return claimView(claim);
    }

    private Policy policyView(WarrantyPolicy p) {
        ServiceOffering s = services.findById(p.getServiceId()).orElse(null);
        return new Policy(p.getId(), p.getServiceId(), s == null ? null : s.getName(),
                s == null ? null : s.getCategorySlug(), p.getDurationDays(), p.getTerms(),
                p.getEffectiveFrom(), p.isActive(), p.getCreatedAt(), p.getUpdatedAt());
    }

    private Claim claimView(WarrantyClaim c) {
        Booking b = bookings.findById(c.getBookingId()).orElse(null);
        ServiceOffering s = services.findById(c.getServiceId()).orElse(null);
        Instant completed = b == null ? null : bookingHistory.findByBookingIdOrderByOccurredAtDesc(b.getId()).stream()
                .filter(h -> h.getNewStatus() == BookingStatus.COMPLETED)
                .map(BookingStatusHistory::getOccurredAt).findFirst().orElse(null);
        return new Claim(c.getId(), c.getClaimReference(), c.getBookingId(), b == null ? null : b.getBookingReference(),
                c.getCustomerId(), name(c.getCustomerId()), c.getProviderId(), name(c.getProviderId()),
                c.getServiceId(), s == null ? null : s.getName(), s == null ? null : s.getCategorySlug(),
                c.getReason(), c.getStatus(), c.getDecisionReason(), completed, c.getPolicyDurationDays(),
                c.getPolicyTermsSnapshot(), completed == null ? null : completed.plus(Duration.ofDays(c.getPolicyDurationDays())),
                c.getCreatedAt(), c.getUpdatedAt());
    }

    private String name(UUID id) {
        return id == null ? null : users.findById(id).map(UserAccount::getFullName).orElse(null);
    }
}
