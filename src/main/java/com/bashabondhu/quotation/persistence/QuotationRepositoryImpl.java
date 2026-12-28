package com.bashabondhu.quotation.persistence;

import com.bashabondhu.catalog.domain.ServicePricingVersion;
import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

@Repository
public class QuotationRepositoryImpl implements QuotationRepositoryCustom {
    private final MongoTemplate mongo;

    public QuotationRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<Quotation> findByIdForUpdate(UUID id) {
        return Optional.ofNullable(mongo.findById(id, Quotation.class));
    }

    @Override
    public long countWithComplaints() {
        return mongo.count(new Query(Criteria.where("complaint_summary").ne(null)), Quotation.class);
    }

    @Override
    public long countSuspicious(LocalDate today, int threshold) {
        Query qQuery = new Query();
        qQuery.fields().include("service_id", "amount");
        List<Quotation> allQuotes = mongo.find(qQuery, Quotation.class);
        if (allQuotes.isEmpty()) return 0L;

        Set<UUID> serviceIds = new HashSet<>();
        for (Quotation q : allQuotes) {
            if (q.getServiceId() != null) serviceIds.add(q.getServiceId());
        }
        if (serviceIds.isEmpty()) return 0L;

        Query pQuery = new Query(Criteria.where("service_id").in(serviceIds)
                .and("effective_from").lte(today));
        List<ServicePricingVersion> versions = mongo.find(pQuery, ServicePricingVersion.class);
        Map<UUID, ServicePricingVersion> latestByService = new HashMap<>();
        for (ServicePricingVersion v : versions) {
            ServicePricingVersion existing = latestByService.get(v.getServiceId());
            if (existing == null || v.getEffectiveFrom().isAfter(existing.getEffectiveFrom())) {
                latestByService.put(v.getServiceId(), v);
            }
        }

        BigDecimal hundred = BigDecimal.valueOf(100);
        BigDecimal limit = BigDecimal.valueOf(threshold);
        long count = 0;
        for (Quotation q : allQuotes) {
            ServicePricingVersion base = latestByService.get(q.getServiceId());
            if (base == null || base.getDefaultPrice() == null || base.getDefaultPrice().signum() <= 0) continue;
            if (q.getAmount() == null) continue;
            BigDecimal pct = q.getAmount().subtract(base.getDefaultPrice()).abs()
                    .multiply(hundred)
                    .divide(base.getDefaultPrice(), 4, RoundingMode.HALF_UP);
            if (pct.compareTo(limit) > 0) count++;
        }
        return count;
    }

    @Override
    public Page<Quotation> search(String term, Set<UUID> matchingBookingIds, QuotationStatus status,
                                  boolean expiredOnly, boolean complaintsOnly, Instant now, Pageable pageable) {
        Query query = buildQuery(term, matchingBookingIds, status, expiredOnly, complaintsOnly, now);
        long total = mongo.count(query, Quotation.class);
        query.with(pageable);
        List<Quotation> rows = mongo.find(query, Quotation.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }

    @Override
    public List<Quotation> searchAll(String term, Set<UUID> matchingBookingIds, QuotationStatus status,
                                     boolean expiredOnly, boolean complaintsOnly, Instant now) {
        Query query = buildQuery(term, matchingBookingIds, status, expiredOnly, complaintsOnly, now);
        return mongo.find(query, Quotation.class);
    }

    private Query buildQuery(String term, Set<UUID> matchingBookingIds, QuotationStatus status,
                             boolean expiredOnly, boolean complaintsOnly, Instant now) {
        List<Criteria> filters = new ArrayList<>();
        if (term != null && !term.isBlank()) {
            String trimmed = term.trim();
            List<Criteria> ors = new ArrayList<>();
            ors.add(Criteria.where("quotation_reference").regex(Pattern.quote(trimmed), "i"));
            if (matchingBookingIds != null && !matchingBookingIds.isEmpty()) {
                ors.add(Criteria.where("booking_id").in(matchingBookingIds));
            }
            try {
                ors.add(Criteria.where("booking_id").is(UUID.fromString(trimmed)));
            } catch (IllegalArgumentException ignored) {}
            filters.add(new Criteria().orOperator(ors));
        }
        if (status != null) {
            if (status == QuotationStatus.SUBMITTED) {
                filters.add(Criteria.where("status").in(QuotationStatus.SUBMITTED, QuotationStatus.SENT));
            } else if (status == QuotationStatus.REJECTED) {
                filters.add(Criteria.where("status").in(QuotationStatus.REJECTED, QuotationStatus.DECLINED));
            } else if (status == QuotationStatus.EXPIRED) {
                filters.add(new Criteria().orOperator(
                        Criteria.where("status").is(QuotationStatus.EXPIRED),
                        new Criteria().andOperator(
                                Criteria.where("status").in(QuotationStatus.SUBMITTED, QuotationStatus.SENT),
                                Criteria.where("valid_until").lt(now))));
            } else {
                filters.add(Criteria.where("status").is(status));
            }
        }
        if (expiredOnly) {
            filters.add(new Criteria().andOperator(
                    Criteria.where("status").in(QuotationStatus.SUBMITTED, QuotationStatus.SENT),
                    Criteria.where("valid_until").lt(now)));
        }
        if (complaintsOnly) {
            filters.add(Criteria.where("complaint_summary").ne(null));
        }
        Query query = new Query();
        if (!filters.isEmpty()) query.addCriteria(new Criteria().andOperator(filters));
        return query;
    }
}
