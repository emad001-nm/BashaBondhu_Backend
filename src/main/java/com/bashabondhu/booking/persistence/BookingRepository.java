package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import java.util.UUID;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, UUID>, JpaSpecificationExecutor<Booking> {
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

    @Query("select b.status as status, count(b) as total from Booking b group by b.status")
    List<StatusCount> statusCounts();

    @Query("select b.serviceId as serviceId, count(b) as bookingCount from Booking b where b.status not in :excluded group by b.serviceId")
    List<ServiceBookingCount> countServiceBookings(@Param("excluded") Collection<BookingStatus> excluded);

    @Query("select b.providerId as providerId, count(b) as bookingCount from Booking b " +
            "where b.providerId in :providerIds and b.status in :statuses group by b.providerId")
    List<ProviderBookingCount> countByProviderIdsAndStatusIn(@Param("providerIds") Collection<UUID> providerIds,
                                                             @Param("statuses") Collection<BookingStatus> statuses);

    @Query("select distinct b.providerId as providerId, b.serviceId as serviceId from Booking b " +
            "where b.providerId in :providerIds and b.status in :statuses")
    List<ProviderServicePair> findDistinctServicesByProviderIdsAndStatusIn(@Param("providerIds") Collection<UUID> providerIds,
                                                                           @Param("statuses") Collection<BookingStatus> statuses);

    long countByServiceIdAndStatusNotIn(UUID serviceId, Collection<BookingStatus> excluded);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") UUID id);
    long countByStatus(BookingStatus status);
    long countByStatusIn(Collection<BookingStatus> statuses);
    long countByProviderIdAndStatusIn(UUID providerId, Collection<BookingStatus> statuses);
    List<Booking> findByCustomerIdOrderByScheduledAtDesc(UUID customerId);
    List<Booking> findByLocationIdInAndServiceIdIn(Collection<UUID> locationIds, Collection<UUID> serviceIds);
    List<Booking> findByProviderIdOrderByScheduledAtDesc(UUID providerId);
    List<Booking> findByStatusOrderByScheduledAtAsc(BookingStatus status);
    List<Booking> findByProviderIdAndStatusInAndScheduledAtBetween(UUID providerId, Collection<BookingStatus> statuses,
            Instant from, Instant to);
}
