package com.bashabondhu.booking.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.api.BookingTransitionRequest;
import com.bashabondhu.booking.api.CreateBookingRequest;
import com.bashabondhu.booking.api.BookingView;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.BookingStatusHistory;
import com.bashabondhu.booking.domain.BookingEvidenceStage;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingWorkflowService {
    private static final Set<BookingStatus> LIVE_PROVIDER_BOOKINGS = Set.of(BookingStatus.PROVIDER_ASSIGNED,
            BookingStatus.CONFIRMED, BookingStatus.PROVIDER_ON_THE_WAY, BookingStatus.ARRIVED,
            BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE);
    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository history;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final BookingEvidenceService evidence;

    public BookingWorkflowService(BookingRepository bookings, BookingStatusHistoryRepository history,
            ServiceOfferingRepository services, LocationRepository locations, ServiceAreaCoverageRepository coverages,
            ProviderAreaAvailabilityRepository providerAreas, UserAccountRepository users, AdminAuditRepository audits,
            BookingEvidenceService evidence) {
        this.bookings = bookings; this.history = history; this.services = services; this.locations = locations;
        this.coverages = coverages; this.providerAreas = providerAreas; this.users = users; this.audits = audits; this.evidence = evidence;
    }

    @Transactional
    public BookingView create(UUID customerId, CreateBookingRequest request) {
        requireRole(customerId, Role.CUSTOMER);
        ServiceOffering service = services.findByIdAndActiveTrue(request.serviceId())
                .orElseThrow(() -> new NotFoundException("Active service not found."));
        LocationNode location = locations.findById(request.locationId()).filter(LocationNode::isActive)
                .orElseThrow(() -> new NotFoundException("Active service location not found."));
        if (!isCovered(location)) throw new ConflictException("This service is not available in the selected location.");
        if (request.serviceAddress().trim().length() < 5) throw new ConflictException("Enter a complete service address.");
        BigDecimal value = service.getStartingPrice() == null ? BigDecimal.ZERO : service.getStartingPrice();
        Booking booking = bookings.save(new Booking(reference(), customerId, null, service.getId(), location.getId(),
                request.serviceAddress().trim(), request.scheduledAt(), value, BookingStatus.PENDING));
        history.save(new BookingStatusHistory(booking.getId(), null, BookingStatus.PENDING,
                "Customer requested service.", customerId, "CUSTOMER"));
        return view(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingView> customerBookings(UUID customerId) {
        requireRole(customerId, Role.CUSTOMER);
        return bookings.findByCustomerIdOrderByScheduledAtDesc(customerId).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingView> providerRequests(UUID providerId) {
        requireRole(providerId, Role.PROVIDER);
        return bookings.findByProviderIdOrderByScheduledAtDesc(providerId).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingView> availableRequests(UUID providerId) {
        requireRole(providerId, Role.PROVIDER);
        return bookings.findByStatusOrderByScheduledAtAsc(BookingStatus.PENDING).stream()
                .filter(item -> providerAreas.findByProviderIdAndLocationId(providerId, item.getLocationId())
                        .filter(ProviderAreaAvailability::isAvailable).isPresent())
                .map(this::view).toList();
    }

    @Transactional
    public BookingView transition(UUID actorId, UUID bookingId, BookingTransitionRequest request) {
        var actor = requireRoleAccount(actorId);
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking not found."));
        BookingStatus next = request.status();
        String reason = request.reason() == null || request.reason().isBlank() ? "Status updated." : request.reason().trim();
        BookingStatus previous = booking.getStatus();
        if (actor.getRole() == Role.CUSTOMER) {
            if (!booking.getCustomerId().equals(actorId)) throw new NotFoundException("Booking not found.");
            boolean valid = (next == BookingStatus.CONFIRMED && previous == BookingStatus.PROVIDER_ASSIGNED)
                    || (next == BookingStatus.CUSTOMER_CONFIRMED && previous == BookingStatus.COMPLETED)
                    || (next == BookingStatus.CANCELLED && (previous == BookingStatus.PENDING || previous == BookingStatus.CONFIRMED));
            if (!valid) throw new ConflictException("This booking action is not available in its current status.");
            if (next == BookingStatus.CANCELLED && (request.reason() == null || request.reason().isBlank()))
                throw new ConflictException("A cancellation reason is required.");
        } else if (actor.getRole() == Role.PROVIDER) {
            if (next == BookingStatus.PROVIDER_ASSIGNED) {
                if (previous != BookingStatus.PENDING || !isProviderAvailable(actorId, booking))
                    throw new ConflictException("This request is not available to this provider.");
                ensureNoScheduleConflict(actorId, booking);
                booking.assignProvider(actorId);
                next = BookingStatus.PROVIDER_ASSIGNED;
            } else {
                if (!actorId.equals(booking.getProviderId())) throw new NotFoundException("Booking not found.");
                boolean valid = (previous == BookingStatus.CONFIRMED && next == BookingStatus.PROVIDER_ON_THE_WAY)
                        || (previous == BookingStatus.PROVIDER_ON_THE_WAY && next == BookingStatus.ARRIVED)
                        || (previous == BookingStatus.ARRIVED && next == BookingStatus.IN_PROGRESS
                            && evidence.exists(bookingId, BookingEvidenceStage.BEFORE_SERVICE))
                        || (previous == BookingStatus.IN_PROGRESS && next == BookingStatus.COMPLETED
                            && evidence.exists(bookingId, BookingEvidenceStage.AFTER_SERVICE))
                        || (previous == BookingStatus.PROVIDER_ASSIGNED && next == BookingStatus.REJECTED);
                if (!valid) throw new ConflictException("This provider update is not available in the current status.");
            }
        } else {
            throw new ConflictException("Use the audited administrator override for this booking action.");
        }
        if (previous != next) booking.changeStatus(next, reason);
        history.save(new BookingStatusHistory(booking.getId(), previous, next, reason, actorId, actor.getRole().name()));
        if (next == BookingStatus.CANCELLED || next == BookingStatus.DISPUTED)
            audits.save(new AdminAuditRecord(actorId, "BOOKING_" + next.name(), "BOOKING", booking.getBookingReference(),
                    previous.name(), next.name() + "; reason=" + reason, null));
        return view(booking);
    }

    private boolean isProviderAvailable(UUID providerId, Booking booking) {
        return providerAreas.findByProviderIdAndLocationId(providerId, booking.getLocationId())
                .filter(ProviderAreaAvailability::isAvailable).isPresent();
    }
    private void ensureNoScheduleConflict(UUID providerId, Booking requested) {
        ServiceOffering newService = services.findById(requested.getServiceId()).orElseThrow();
        Instant start = requested.getScheduledAt();
        Instant end = start.plus(Duration.ofMinutes(duration(newService)));
        List<Booking> candidates = bookings.findByProviderIdAndStatusInAndScheduledAtBetween(providerId,
                LIVE_PROVIDER_BOOKINGS, start.minus(Duration.ofDays(2)), end.plus(Duration.ofDays(2)));
        for (Booking existing : candidates) {
            ServiceOffering oldService = services.findById(existing.getServiceId()).orElse(null);
            if (oldService == null) continue;
            Instant oldEnd = existing.getScheduledAt().plus(Duration.ofMinutes(duration(oldService)));
            if (start.isBefore(oldEnd) && existing.getScheduledAt().isBefore(end))
                throw new ConflictException("Provider already has a booking during this time.");
        }
    }
    private int duration(ServiceOffering service) { return service.getEstimatedMinutes() == null ? 60 : service.getEstimatedMinutes(); }
    private boolean isCovered(LocationNode location) {
        LocationNode cursor = location;
        while (cursor != null) {
            ServiceAreaCoverage coverage = coverages.findByLocationId(cursor.getId()).orElse(null);
            if (coverage != null) return coverage.getStatus() == ServiceCoverageStatus.ACTIVE;
            cursor = cursor.getParentId() == null ? null : locations.findById(cursor.getParentId()).orElse(null);
        }
        return false;
    }
    private com.bashabondhu.auth.domain.UserAccount requireRoleAccount(UUID id) {
        return users.findById(id).filter(user -> user.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("Active account not found."));
    }
    private void requireRole(UUID id, Role role) {
        if (requireRoleAccount(id).getRole() != role) throw new ConflictException("This account cannot perform this booking action.");
    }
    private BookingView view(Booking booking) {
        Map<UUID, String> names = new HashMap<>();
        users.findAllById(booking.getProviderId() == null ? List.of(booking.getCustomerId()) : List.of(booking.getCustomerId(), booking.getProviderId()))
                .forEach(user -> names.put(user.getId(), user.getFullName()));
        String serviceName = services.findById(booking.getServiceId()).map(ServiceOffering::getName).orElse(null);
        String locationName = locations.findById(booking.getLocationId()).map(LocationNode::getName).orElse(null);
        boolean delayed = booking.getScheduledAt().isBefore(Instant.now()) && LIVE_PROVIDER_BOOKINGS.contains(booking.getStatus());
        return new BookingView(booking.getId(), booking.getBookingReference(), booking.getCustomerId(), names.get(booking.getCustomerId()), null,
                booking.getProviderId(), names.get(booking.getProviderId()), null, booking.getServiceId(), serviceName,
                booking.getLocationId(), locationName, booking.getServiceAddress(), booking.getScheduledAt(), booking.getBookingValue(),
                booking.getStatus(), delayed, booking.getCancellationReason(), booking.getDisputeSummary(), booking.getCreatedAt(), booking.getUpdatedAt());
    }
    private String reference() { return "BB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase(); }
}
