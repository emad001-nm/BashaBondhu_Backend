package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface BookingRepositoryCustom {
    List<BookingRepository.StatusCount> statusCounts();
    List<BookingRepository.ServiceBookingCount> countServiceBookings(Collection<BookingStatus> excluded);
    List<BookingRepository.ProviderBookingCount> countByProviderIdsAndStatusIn(
            Collection<UUID> providerIds, Collection<BookingStatus> statuses);
    List<BookingRepository.ProviderServicePair> findDistinctServicesByProviderIdsAndStatusIn(
            Collection<UUID> providerIds, Collection<BookingStatus> statuses);
    Optional<Booking> findByIdForUpdate(UUID id);
    long countDelayed();
    Page<Booking> search(String reference, Set<UUID> customerIds, Set<UUID> providerIds,
                         UUID locationId, UUID serviceId, BookingStatus status, boolean delayed, Pageable pageable);
}
