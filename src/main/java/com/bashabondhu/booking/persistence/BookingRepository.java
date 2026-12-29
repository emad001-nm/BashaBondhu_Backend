package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends MongoRepository<Booking, UUID>, BookingRepositoryCustom {
    interface ServiceBookingCount {
        UUID getServiceId();
        Long getBookingCount();
    }

    interface ProviderBookingCount {
        UUID getProviderId();
        Long getBookingCount();
    }

    interface ProviderServicePair {
        UUID getProviderId();
        UUID getServiceId();
    }

    interface StatusCount {
        BookingStatus getStatus();
        Long getTotal();
    }

    long countByServiceIdAndStatusNotIn(UUID serviceId, Collection<BookingStatus> excluded);
    long countByStatus(BookingStatus status);
    long countByStatusIn(Collection<BookingStatus> statuses);
    long countByProviderIdAndStatusIn(UUID providerId, Collection<BookingStatus> statuses);
    List<Booking> findByCustomerIdOrderByScheduledAtDesc(UUID customerId);
    List<Booking> findByLocationIdInAndServiceIdIn(Collection<UUID> locationIds, Collection<UUID> serviceIds);
    List<Booking> findByProviderIdOrderByScheduledAtDesc(UUID providerId);
    List<Booking> findByStatusOrderByScheduledAtAsc(BookingStatus status);
    List<Booking> findByProviderIdAndStatusInAndScheduledAtBetween(UUID providerId, Collection<BookingStatus> statuses,
            Instant from, Instant to);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<Booking> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
