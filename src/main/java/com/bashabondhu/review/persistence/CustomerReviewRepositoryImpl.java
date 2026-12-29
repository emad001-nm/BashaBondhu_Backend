package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewReport;
import com.bashabondhu.review.domain.ReviewReportStatus;
import com.bashabondhu.review.domain.ReviewVisibility;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

@Repository
public class CustomerReviewRepositoryImpl implements CustomerReviewRepositoryCustom {
    private final MongoTemplate mongo;

    public CustomerReviewRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<CustomerReviewRepository.ServiceReviewSummary> summarizeByService(ReviewVisibility visibility) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("visibility").is(visibility)),
                Aggregation.group("service_id")
                        .avg("rating").as("averageRating")
                        .count().as("reviewCount"));
        List<Document> docs = mongo.aggregate(agg, CustomerReview.class, Document.class).getMappedResults();
        List<CustomerReviewRepository.ServiceReviewSummary> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            UUID serviceId = asUuid(doc.get("_id"));
            if (serviceId == null) continue;
            Double avg = asDouble(doc.get("averageRating"));
            long count = asLong(doc.get("reviewCount"));
            out.add(new CustomerReviewRepository.ServiceReviewSummary() {
                @Override public UUID getServiceId() { return serviceId; }
                @Override public Double getAverageRating() { return avg; }
                @Override public Long getReviewCount() { return count; }
            });
        }
        return out;
    }

    @Override
    public List<CustomerReviewRepository.ProviderReviewSummary> summarizeByProviders(
            Collection<UUID> providerIds, ReviewVisibility visibility) {
        if (providerIds == null || providerIds.isEmpty()) return List.of();
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("provider_id").in(providerIds).and("visibility").is(visibility)),
                Aggregation.group("provider_id")
                        .avg("rating").as("averageRating")
                        .count().as("reviewCount"));
        List<Document> docs = mongo.aggregate(agg, CustomerReview.class, Document.class).getMappedResults();
        List<CustomerReviewRepository.ProviderReviewSummary> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            UUID providerId = asUuid(doc.get("_id"));
            if (providerId == null) continue;
            Double avg = asDouble(doc.get("averageRating"));
            long count = asLong(doc.get("reviewCount"));
            out.add(new CustomerReviewRepository.ProviderReviewSummary() {
                @Override public UUID getProviderId() { return providerId; }
                @Override public Double getAverageRating() { return avg; }
                @Override public Long getReviewCount() { return count; }
            });
        }
        return out;
    }

    @Override
    public long countBurstFlagged(Instant since, int minimum) {
        Set<UUID> flaggedCustomers = burstCustomerIds(since, minimum);
        if (flaggedCustomers.isEmpty()) return 0L;
        return mongo.count(new Query(Criteria.where("created_at").gte(since)
                .and("customer_id").in(flaggedCustomers)), CustomerReview.class);
    }

    @Override
    public Page<CustomerReview> search(String query, Set<UUID> userIds, ReviewVisibility visibility,
                                       Integer rating, boolean reportedOnly, boolean suspiciousOnly,
                                       Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            List<Criteria> ors = new ArrayList<>();
            ors.add(Criteria.where("body").regex(Pattern.quote(query.trim()), "i"));
            if (userIds != null && !userIds.isEmpty()) {
                ors.add(Criteria.where("customer_id").in(userIds));
                ors.add(Criteria.where("provider_id").in(userIds));
            }
            filters.add(new Criteria().orOperator(ors));
        }
        if (visibility != null) filters.add(Criteria.where("visibility").is(visibility));
        if (rating != null) filters.add(Criteria.where("rating").is(rating));
        if (reportedOnly) {
            List<UUID> reportedReviewIds = mongo.findDistinct(
                    new Query(Criteria.where("status").in(ReviewReportStatus.OPEN, ReviewReportStatus.UNDER_REVIEW)),
                    "review_id", ReviewReport.class, UUID.class);
            if (reportedReviewIds.isEmpty()) return Page.empty(pageable);
            filters.add(Criteria.where("_id").in(reportedReviewIds));
        }
        if (suspiciousOnly) {
            Instant since = Instant.now().minusSeconds(86400);
            Set<UUID> burstCustomers = burstCustomerIds(since, 4);
            if (burstCustomers.isEmpty()) return Page.empty(pageable);
            filters.add(Criteria.where("customer_id").in(burstCustomers));
            filters.add(Criteria.where("created_at").gte(since));
        }
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, CustomerReview.class);
        mongoQuery.with(pageable);
        List<CustomerReview> rows = mongo.find(mongoQuery, CustomerReview.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }

    @Override
    public Set<UUID> burstCustomerIds(Instant since, int minimum) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("created_at").gte(since)),
                Aggregation.group("customer_id").count().as("cnt"),
                Aggregation.match(Criteria.where("cnt").gte(minimum)));
        List<Document> docs = mongo.aggregate(agg, CustomerReview.class, Document.class).getMappedResults();
        Set<UUID> ids = new HashSet<>(docs.size());
        for (Document doc : docs) {
            UUID id = asUuid(doc.get("_id"));
            if (id != null) ids.add(id);
        }
        return ids;
    }

    private static long asLong(Object val) { return val instanceof Number n ? n.longValue() : 0L; }
    private static Double asDouble(Object val) { return val instanceof Number n ? n.doubleValue() : null; }
    private static UUID asUuid(Object val) {
        if (val instanceof UUID u) return u;
        if (val instanceof String s) {
            try { return UUID.fromString(s); } catch (IllegalArgumentException ignored) { return null; }
        }
        return null;
    }
}
