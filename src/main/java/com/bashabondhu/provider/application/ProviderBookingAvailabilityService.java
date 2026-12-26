package com.bashabondhu.provider.application;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.provider.domain.ProviderPublicProfile;
import com.bashabondhu.provider.persistence.ProviderPublicProfileRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ProviderBookingAvailabilityService {
    private static final ZoneId PLATFORM_ZONE = ZoneId.of("Asia/Dhaka");
    private static final Set<BookingStatus> LIVE = Set.of(BookingStatus.PROVIDER_ASSIGNED, BookingStatus.CONFIRMED,
            BookingStatus.PROVIDER_ON_THE_WAY, BookingStatus.ARRIVED, BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE);
    private final ProviderPublicProfileRepository profiles;
    private final BookingRepository bookings;
    private final ServiceOfferingRepository services;

    public ProviderBookingAvailabilityService(ProviderPublicProfileRepository profiles, BookingRepository bookings,
            ServiceOfferingRepository services) {
        this.profiles = profiles;
        this.bookings = bookings;
        this.services = services;
    }

    public boolean isAvailable(UUID providerId, Booking requested) {
        ProviderPublicProfile profile = profiles.findById(providerId).orElse(null);
        if (profile != null) {
            if (!profile.isBookingAvailable()) return false;
            var appointment = requested.getScheduledAt().atZone(PLATFORM_ZONE);
            LocalDate date = appointment.toLocalDate();
            if (profile.getBlockedDates().stream().anyMatch(blocked -> blocked.getDate().equals(date))) return false;
            List<ProviderPublicProfile.WorkingScheduleSlot> weekly = profile.getWorkingSchedule();
            // Older provider accounts without a saved weekly schedule keep their existing availability behavior.
            if (!weekly.isEmpty()) {
                var slot = weekly.stream().filter(day -> day.isActive() && day.getDayOfWeek() == appointment.getDayOfWeek())
                        .findFirst().orElse(null);
                if (slot == null || slot.getStartTime() == null || slot.getEndTime() == null) return false;
                LocalTime start = appointment.toLocalTime();
                LocalTime end = start.plusMinutes(duration(requested));
                if (!end.isAfter(start) || start.isBefore(slot.getStartTime()) || end.isAfter(slot.getEndTime())) return false;
                if (slot.getBreakStart() != null && start.isBefore(slot.getBreakEnd()) && end.isAfter(slot.getBreakStart())) return false;
            }
        }
        return !hasBookingConflict(providerId, requested);
    }

    public void requireAvailable(UUID providerId, Booking requested) {
        if (!isAvailable(providerId, requested))
            throw new ConflictException("This appointment falls outside your saved availability or overlaps another booking.");
    }

    private boolean hasBookingConflict(UUID providerId, Booking requested) {
        Instant start = requested.getScheduledAt();
        Instant end = start.plus(Duration.ofMinutes(duration(requested)));
        List<Booking> candidates = bookings.findByProviderIdAndStatusInAndScheduledAtBetween(providerId, LIVE,
                start.minus(Duration.ofDays(2)), end.plus(Duration.ofDays(2)));
        return candidates.stream().filter(existing -> !existing.getId().equals(requested.getId())).anyMatch(existing -> {
            Instant oldStart = existing.getScheduledAt();
            Instant oldEnd = oldStart.plus(Duration.ofMinutes(duration(existing)));
            return start.isBefore(oldEnd) && oldStart.isBefore(end);
        });
    }

    private int duration(Booking booking) {
        ServiceOffering service = services.findById(booking.getServiceId()).orElse(null);
        return service == null || service.getEstimatedMinutes() == null ? 60 : service.getEstimatedMinutes();
    }
}
