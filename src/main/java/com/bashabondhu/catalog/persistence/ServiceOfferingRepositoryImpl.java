package com.bashabondhu.catalog.persistence;

import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.regex.Pattern;

@Repository
public class ServiceOfferingRepositoryImpl implements ServiceOfferingRepositoryCustom {
    private static final Set<BookingStatus> EXCLUDED_POPULARITY_STATUSES = Set.of(
            BookingStatus.CANCELLED, BookingStatus.REJECTED, BookingStatus.EXPIRED);

    private final MongoTemplate mongo;
    private final BookingRepository bookings;
    private final CustomerReviewRepository reviews;
    private final Executor executor;

    public ServiceOfferingRepositoryImpl(MongoTemplate mongo,
                                         @Lazy BookingRepository bookings,
                                         @Lazy CustomerReviewRepository reviews,
                                         @Qualifier("applicationTaskExecutor") Executor executor) {
        this.mongo = mongo;
        this.bookings = bookings;
        this.reviews = reviews;
        this.executor = executor;
    }

    @Override
    public Page<ServiceOffering> search(String query, String categorySlug, Boolean active, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (categorySlug != null && !categorySlug.isBlank()) {
            filters.add(Criteria.where("category_slug")
                    .regex("^" + Pattern.quote(categorySlug.trim()) + "$", "i"));
        }
        if (active != null) filters.add(Criteria.where("active").is(active));
        if (query != null && !query.isBlank()) {
            String escaped = Pattern.quote(query.trim());
            filters.add(new Criteria().orOperator(
                    Criteria.where("name").regex(escaped, "i"),
                    Criteria.where("slug").regex(escaped, "i"),
                    Criteria.where("category_slug").regex(escaped, "i")));
        }
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, ServiceOffering.class);
        mongoQuery.with(pageable);
        List<ServiceOffering> rows = mongo.find(mongoQuery, ServiceOffering.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }

    @Override
    public List<ServiceOfferingRepository.PopularCatalogRow> findPopularActivePage(int limit, long offset, Set<String> activeCategorySlugs) {
        if (activeCategorySlugs == null || activeCategorySlugs.isEmpty()) return List.of();
        Query activeQuery = new Query(Criteria.where("active").is(true).and("category_slug").in(activeCategorySlugs));
        activeQuery.fields().include("_id", "name");
        List<ServiceOffering> activeServices = mongo.find(activeQuery, ServiceOffering.class);
        if (activeServices.isEmpty()) return List.of();

        var bookingCountsFuture = CompletableFuture.supplyAsync(
                () -> bookings.countServiceBookings(EXCLUDED_POPULARITY_STATUSES), executor);
        var reviewSummariesFuture = CompletableFuture.supplyAsync(
                () -> reviews.summarizeByService(ReviewVisibility.PUBLISHED), executor);
        Map<UUID, Long> bookingCounts = new HashMap<>();
        bookingCountsFuture.join().forEach(row -> bookingCounts.put(row.getServiceId(), row.getBookingCount()));

        Map<UUID, CustomerReviewRepository.ServiceReviewSummary> reviewSummaries = new HashMap<>();
        reviewSummariesFuture.join().forEach(row -> reviewSummaries.put(row.getServiceId(), row));

        List<RankedRow> ranked = new ArrayList<>(activeServices.size());
        for (ServiceOffering svc : activeServices) {
            long bCount = bookingCounts.getOrDefault(svc.getId(), 0L);
            var rev = reviewSummaries.get(svc.getId());
            Double avg = rev == null ? null : rev.getAverageRating();
            long rCount = rev == null || rev.getReviewCount() == null ? 0L : rev.getReviewCount();
            ranked.add(new RankedRow(svc.getId(), svc.getName(), bCount, avg, rCount));
        }

        ranked.sort(Comparator
                .comparingLong(RankedRow::bookingCount).reversed()
                .thenComparing((RankedRow r) -> r.averageRating() == null ? 0.0 : r.averageRating(), Comparator.reverseOrder())
                .thenComparing(r -> r.name() == null ? "" : r.name(), String.CASE_INSENSITIVE_ORDER));

        int from = (int) Math.min(Math.max(0L, offset), ranked.size());
        int to = Math.min(from + Math.max(0, limit), ranked.size());
        return ranked.subList(from, to).stream()
                .map(row -> (ServiceOfferingRepository.PopularCatalogRow) new ServiceOfferingRepository.PopularCatalogRow() {
                    @Override public UUID getId() { return row.id(); }
                    @Override public Long getBookingCount() { return row.bookingCount(); }
                    @Override public Double getAverageRating() { return row.averageRating(); }
                    @Override public Long getReviewCount() { return row.reviewCount(); }
                })
                .toList();
    }

    @Override
    public long countActiveByCategorySlugs(Set<String> activeCategorySlugs) {
        if (activeCategorySlugs == null || activeCategorySlugs.isEmpty()) return 0L;
        return mongo.count(new Query(Criteria.where("active").is(true).and("category_slug").in(activeCategorySlugs)), ServiceOffering.class);
    }

    @Override
    public List<String> findActiveCategorySlugs() {
        List<String> slugs = mongo.findDistinct(
                new Query(Criteria.where("active").is(true)),
                "category_slug",
                ServiceOffering.class,
                String.class);
        List<String> sorted = new ArrayList<>(slugs);
        sorted.sort(Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
        return sorted;
    }

    @Override
    public long countActiveCategories() {
        return findActiveCategorySlugs().size();
    }

    @Override
    public List<ServiceOfferingRepository.CategoryPopularity> categoryPopularity() {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("active").is(true)),
                Aggregation.group("category_slug").count().as("value"),
                Aggregation.sort(Sort.Direction.DESC, "value"),
                Aggregation.limit(8));
        List<Document> docs = mongo.aggregate(agg, ServiceOffering.class, Document.class).getMappedResults();
        List<ServiceOfferingRepository.CategoryPopularity> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            String label = doc.getString("_id");
            Number val = doc.get("value", Number.class);
            long count = val == null ? 0L : val.longValue();
            out.add(new ServiceOfferingRepository.CategoryPopularity() {
                @Override public String getLabel() { return label; }
                @Override public Long getValue() { return count; }
            });
        }
        return out;
    }

    private record RankedRow(UUID id, String name, long bookingCount, Double averageRating, long reviewCount) {}
}
