package com.bashabondhu.promotion.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.promotion.api.PromotionDtos.*;
import com.bashabondhu.promotion.domain.Promotion;
import com.bashabondhu.promotion.persistence.PromotionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class PromotionManagementService {
    private final PromotionRepository promotions;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final AdminAuditRepository audits;
    private final MongoTemplate mongo;

    public PromotionManagementService(PromotionRepository promotions,
                                      ServiceOfferingRepository services,
                                      LocationRepository locations,
                                      AdminAuditRepository audits,
                                      MongoTemplate mongo) {
        this.promotions = promotions;
        this.services = services;
        this.locations = locations;
        this.audits = audits;
        this.mongo = mongo;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        LocalDate today = LocalDate.now();
        long active = promotions.countByActiveTrueAndStartsOnLessThanEqualAndExpiresOnGreaterThanEqual(today, today);
        List<Promotion> all = promotions.findAll();
        return new Summary(
                all.size(),
                active,
                all.stream().filter(p -> p.isActive() && p.getStartsOn().isAfter(today)).count(),
                all.stream().filter(p -> p.getExpiresOn().isBefore(today)).count(),
                all.stream().filter(p -> p.getUsageLimit() != null && p.getUsageCount() >= p.getUsageLimit()).count(),
                all.stream().mapToLong(Promotion::getUsageCount).sum());
    }

    @Transactional(readOnly = true)
    public Page<View> list(String query, String lifecycle, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        LocalDate today = LocalDate.now();
        List<Criteria> filters = new ArrayList<>();
        if (!q.isBlank()) {
            String escaped = Pattern.quote(q);
            filters.add(new Criteria().orOperator(
                    Criteria.where("code").regex(escaped, "i"),
                    Criteria.where("name").regex(escaped, "i"),
                    Criteria.where("description").regex(escaped, "i")));
        }
        if (lifecycle != null && !lifecycle.isBlank()) {
            switch (lifecycle) {
                case "ACTIVE" -> filters.add(new Criteria().andOperator(
                        Criteria.where("active").is(true),
                        Criteria.where("starts_on").lte(today),
                        Criteria.where("expires_on").gte(today)));
                case "SCHEDULED" -> filters.add(new Criteria().andOperator(
                        Criteria.where("active").is(true),
                        Criteria.where("starts_on").gt(today)));
                case "EXPIRED" -> filters.add(Criteria.where("expires_on").lt(today));
                case "INACTIVE" -> filters.add(Criteria.where("active").is(false));
                case "EXHAUSTED" -> filters.add(new Criteria().andOperator(
                        Criteria.where("usage_limit").ne(null),
                        Criteria.where("$expr").is(new org.bson.Document("$gte", List.of("$usage_count", "$usage_limit")))));
                default -> throw new IllegalArgumentException("Unknown promotion status filter.");
            }
        }
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, Promotion.class);
        mongoQuery.with(pageable);
        List<Promotion> rows = mongo.find(mongoQuery, Promotion.class);
        Page<Promotion> page = PageableExecutionUtils.getPage(rows, pageable, () -> total);
        return page.map(this::view);
    }

    @Transactional
    public View create(UUID actor, Request req, String remote) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (promotions.existsByCodeIgnoreCase(code)) throw new ConflictException("This coupon code already exists.");
        validateEligibility(req.eligibleServiceIds(), req.eligibleLocationIds());
        Promotion p = promotions.save(new Promotion(code, req.name(), req.description(), req.discountType(),
                req.discountAmount(), req.minimumBookingValue(), req.maximumDiscount(), req.usageLimit(),
                req.startsOn(), req.expiresOn(), clean(req.eligibleServiceIds()), clean(req.eligibleLocationIds()),
                req.active(), actor));
        audits.save(new AdminAuditRecord(actor, "PROMOTION_CREATED", "PROMOTION", p.getId().toString(), null, describe(p), remote));
        return view(p);
    }

    @Transactional
    public View update(UUID actor, UUID id, Request req, String remote) {
        Promotion p = promotions.findById(id).orElseThrow(() -> new NotFoundException("Promotion not found."));
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (!p.getCode().equals(code)) throw new ConflictException("Coupon code cannot be changed after creation.");
        validateEligibility(req.eligibleServiceIds(), req.eligibleLocationIds());
        String before = describe(p);
        p.update(req.name(), req.description(), req.discountType(), req.discountAmount(), req.minimumBookingValue(),
                req.maximumDiscount(), req.usageLimit(), req.startsOn(), req.expiresOn(),
                clean(req.eligibleServiceIds()), clean(req.eligibleLocationIds()), req.active());
        promotions.save(p);
        audits.save(new AdminAuditRecord(actor, "PROMOTION_UPDATED", "PROMOTION", id.toString(), before, describe(p), remote));
        return view(p);
    }

    @Transactional
    public View setActive(UUID actor, UUID id, ActiveChange req, String remote) {
        Promotion p = promotions.findById(id).orElseThrow(() -> new NotFoundException("Promotion not found."));
        if (req.active() && p.getExpiresOn().isBefore(LocalDate.now()))
            throw new ConflictException("An expired coupon cannot be activated.");
        if (p.isActive() != req.active()) {
            boolean old = p.isActive();
            p.setActive(req.active());
            promotions.save(p);
            audits.save(new AdminAuditRecord(actor, req.active() ? "PROMOTION_ACTIVATED" : "PROMOTION_DEACTIVATED",
                    "PROMOTION", id.toString(), Boolean.toString(old), req.reason().trim(), remote));
        }
        return view(p);
    }

    @Transactional(readOnly = true)
    public List<Option> serviceOptions() {
        return services.findAll(Sort.by("name")).stream()
                .filter(ServiceOffering::isActive)
                .map(s -> new Option(s.getId(), s.getName(), s.getCategorySlug()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Option> locationOptions() {
        return locations.findAll(Sort.by("name")).stream()
                .filter(LocationNode::isActive)
                .map(l -> new Option(l.getId(), l.getName(), l.getCode()))
                .toList();
    }

    private void validateEligibility(Set<UUID> serviceIds, Set<UUID> locationIds) {
        Set<UUID> s = clean(serviceIds), l = clean(locationIds);
        if (s.size() > 200 || l.size() > 500) throw new ConflictException("Eligibility scope is too large.");
        if (!s.isEmpty() && services.findAllById(s).stream().filter(ServiceOffering::isActive).count() != s.size())
            throw new ConflictException("All eligible services must exist and be active.");
        if (!l.isEmpty() && locations.findAllById(l).stream().filter(LocationNode::isActive).count() != l.size())
            throw new ConflictException("All eligible locations must exist and be active.");
    }

    private Set<UUID> clean(Set<UUID> values) { return values == null ? Set.of() : new LinkedHashSet<>(values); }

    private String lifecycle(Promotion p) {
        LocalDate today = LocalDate.now();
        if (!p.isActive()) return "INACTIVE";
        if (p.getExpiresOn().isBefore(today)) return "EXPIRED";
        if (p.getStartsOn().isAfter(today)) return "SCHEDULED";
        if (p.getUsageLimit() != null && p.getUsageCount() >= p.getUsageLimit()) return "EXHAUSTED";
        return "ACTIVE";
    }

    private View view(Promotion p) {
        return new View(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.getDiscountType(),
                p.getDiscountAmount(), p.getMinimumBookingValue(), p.getMaximumDiscount(), p.getUsageLimit(),
                p.getUsageCount(), p.getStartsOn(), p.getExpiresOn(), p.getEligibleServiceIds(),
                p.getEligibleLocationIds(), p.isActive(), lifecycle(p), p.getCreatedAt(), p.getUpdatedAt());
    }

    private String describe(Promotion p) {
        return p.getCode() + " " + p.getDiscountType() + " " + p.getDiscountAmount()
                + " min=" + p.getMinimumBookingValue() + " max=" + p.getMaximumDiscount()
                + " use=" + p.getUsageLimit() + " dates=" + p.getStartsOn() + ".." + p.getExpiresOn()
                + " services=" + p.getEligibleServiceIds() + " locations=" + p.getEligibleLocationIds()
                + " active=" + p.isActive();
    }
}
