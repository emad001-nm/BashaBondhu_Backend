package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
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
public class BookingRepositoryImpl implements BookingRepositoryCustom {
    private static final List<BookingStatus> DELAYABLE_STATUSES = List.of(
            BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.PROVIDER_ASSIGNED,
            BookingStatus.PROVIDER_ON_THE_WAY, BookingStatus.ARRIVED, BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE);

    private final MongoTemplate mongo;

    public BookingRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<BookingRepository.StatusCount> statusCounts() {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.group("status").count().as("total"));
        List<Document> docs = mongo.aggregate(agg, Booking.class, Document.class).getMappedResults();
        List<BookingRepository.StatusCount> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            String status = doc.getString("_id");
            if (status == null) continue;
            long total = numberLong(doc.get("total"));
            BookingStatus parsed = BookingStatus.valueOf(status);
            out.add(new BookingRepository.StatusCount() {
                @Override public BookingStatus getStatus() { return parsed; }
                @Override public Long getTotal() { return total; }
            });
        }
        return out;
    }

    @Override
    public List<BookingRepository.ServiceBookingCount> countServiceBookings(Collection<BookingStatus> excluded) {
        List<BookingStatus> included = Arrays.stream(BookingStatus.values())
                .filter(status -> excluded == null || !excluded.contains(status))
                .toList();
        if (included.isEmpty()) return List.of();
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").in(included)),
                Aggregation.group("service_id").count().as("bookingCount"));
        List<Document> docs = mongo.aggregate(agg, Booking.class, Document.class).getMappedResults();
        List<BookingRepository.ServiceBookingCount> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            UUID serviceId = asUuid(doc.get("_id"));
            if (serviceId == null) continue;
            long count = numberLong(doc.get("bookingCount"));
            out.add(new BookingRepository.ServiceBookingCount() {
                @Override public UUID getServiceId() { return serviceId; }
                @Override public Long getBookingCount() { return count; }
            });
        }
        return out;
    }

    @Override
    public List<BookingRepository.ProviderBookingCount> countByProviderIdsAndStatusIn(
            Collection<UUID> providerIds, Collection<BookingStatus> statuses) {
        if (providerIds == null || providerIds.isEmpty()) return List.of();
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("provider_id").in(providerIds).and("status").in(statuses)),
                Aggregation.group("provider_id").count().as("bookingCount"));
        List<Document> docs = mongo.aggregate(agg, Booking.class, Document.class).getMappedResults();
        List<BookingRepository.ProviderBookingCount> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            UUID providerId = asUuid(doc.get("_id"));
            if (providerId == null) continue;
            long count = numberLong(doc.get("bookingCount"));
            out.add(new BookingRepository.ProviderBookingCount() {
                @Override public UUID getProviderId() { return providerId; }
                @Override public Long getBookingCount() { return count; }
            });
        }
        return out;
    }

    @Override
    public List<BookingRepository.ProviderServicePair> findDistinctServicesByProviderIdsAndStatusIn(
            Collection<UUID> providerIds, Collection<BookingStatus> statuses) {
        if (providerIds == null || providerIds.isEmpty()) return List.of();
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("provider_id").in(providerIds).and("status").in(statuses)),
                Aggregation.group("provider_id", "service_id"));
        List<Document> docs = mongo.aggregate(agg, Booking.class, Document.class).getMappedResults();
        List<BookingRepository.ProviderServicePair> out = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            Document id = doc.get("_id", Document.class);
            if (id == null) continue;
            UUID providerId = asUuid(id.get("provider_id"));
            UUID serviceId = asUuid(id.get("service_id"));
            if (providerId == null || serviceId == null) continue;
            out.add(new BookingRepository.ProviderServicePair() {
                @Override public UUID getProviderId() { return providerId; }
                @Override public UUID getServiceId() { return serviceId; }
            });
        }
        return out;
    }

    @Override
    public Optional<Booking> findByIdForUpdate(UUID id) {
        // Optimistic concurrency via @Version protects Booking updates in MongoDB.
        return Optional.ofNullable(mongo.findById(id, Booking.class));
    }

    @Override
    public long countDelayed() {
        Query query = new Query(delayedCriteria());
        return mongo.count(query, Booking.class);
    }

    @Override
    public Page<Booking> search(String reference, Set<UUID> customerIds, Set<UUID> providerIds,
                                UUID locationId, UUID serviceId, BookingStatus status,
                                boolean delayed, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (reference != null && !reference.isBlank()) {
            filters.add(Criteria.where("booking_reference").regex(Pattern.quote(reference.trim()), "i"));
        }
        if (customerIds != null) filters.add(Criteria.where("customer_id").in(customerIds));
        if (providerIds != null) filters.add(Criteria.where("provider_id").in(providerIds));
        if (locationId != null) filters.add(Criteria.where("location_id").is(locationId));
        if (serviceId != null) filters.add(Criteria.where("service_id").is(serviceId));
        if (status != null) filters.add(Criteria.where("status").is(status));
        if (delayed) filters.add(delayedCriteria());

        Query query = new Query();
        if (!filters.isEmpty()) query.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(query, Booking.class);
        query.with(pageable);
        List<Booking> rows = mongo.find(query, Booking.class);
        return PageableExecutionUtils.getPage(rows, pageable, () -> total);
    }

    private Criteria delayedCriteria() {
        return new Criteria().andOperator(
                Criteria.where("scheduled_at").lt(Instant.now()),
                Criteria.where("status").in(DELAYABLE_STATUSES));
    }

    private static long numberLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    private static UUID asUuid(Object val) {
        if (val instanceof UUID u) return u;
        if (val instanceof String s) {
            try { return UUID.fromString(s); } catch (IllegalArgumentException ignored) { return null; }
        }
        return null;
    }
}
