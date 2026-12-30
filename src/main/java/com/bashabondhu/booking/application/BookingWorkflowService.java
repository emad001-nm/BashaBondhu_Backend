package com.bashabondhu.booking.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.api.BookingTransitionRequest;
import com.bashabondhu.booking.api.CreateBookingRequest;
import com.bashabondhu.booking.api.ProviderBookingDeclineRequest;
import com.bashabondhu.booking.api.BookingView;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingMethod;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.BookingStatusHistory;
import com.bashabondhu.booking.domain.BookingEvidenceStage;
import com.bashabondhu.booking.domain.ProviderBookingDecline;
import com.bashabondhu.booking.domain.ProviderJobUpdateStatus;
import com.bashabondhu.booking.domain.ProviderJobUpdateType;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.booking.persistence.ProviderBookingDeclineRepository;
import com.bashabondhu.booking.persistence.ProviderJobUpdateRepository;
import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.notification.domain.NotificationChannel;
import com.bashabondhu.notification.domain.NotificationDelivery;
import com.bashabondhu.notification.domain.NotificationDeliveryStatus;
import com.bashabondhu.notification.domain.NotificationEvent;
import com.bashabondhu.notification.persistence.NotificationDeliveryRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.application.ProviderBookingAvailabilityService;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingWorkflowService {
    private static final Set<BookingStatus> LIVE_PROVIDER_BOOKINGS = Set.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.PROVIDER_ASSIGNED,
            BookingStatus.PROVIDER_ON_THE_WAY,
            BookingStatus.ARRIVED,
            BookingStatus.IN_PROGRESS,
            BookingStatus.ACTIVE);

    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository history;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final BookingEvidenceService evidence;
    private final ServicePricingVersionRepository pricingVersions;
    private final NotificationDeliveryRepository notifications;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ProviderBookingDeclineRepository declines;
    private final ProviderJobUpdateRepository jobUpdates;
    private final ProviderBookingAvailabilityService availability;

    public BookingWorkflowService(BookingRepository bookings, BookingStatusHistoryRepository history,
            ServiceOfferingRepository services, LocationRepository locations, ServiceAreaCoverageRepository coverages,
            ProviderAreaAvailabilityRepository providerAreas, UserAccountRepository users, AdminAuditRepository audits,
            BookingEvidenceService evidence, ServicePricingVersionRepository pricingVersions,
            NotificationDeliveryRepository notifications, ProviderServiceCapabilityRepository capabilities,
            ProviderBookingDeclineRepository declines, ProviderJobUpdateRepository jobUpdates,
            ProviderBookingAvailabilityService availability) {
        this.bookings = bookings; this.history = history; this.services = services; this.locations = locations;
        this.coverages = coverages; this.providerAreas = providerAreas; this.users = users; this.audits = audits;
        this.evidence = evidence; this.pricingVersions = pricingVersions; this.notifications = notifications;
        this.capabilities = capabilities;
        this.declines = declines;
        this.jobUpdates = jobUpdates;
        this.availability = availability;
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

        boolean requiresQuote = service.getPricingMethod() == PricingMethod.QUOTATION_REQUIRED
                || service.getPricingMethod() == PricingMethod.INSPECTION_REQUIRED;
        BookingMethod method = request.bookingMethod() == null
                ? (requiresQuote ? BookingMethod.REQUEST_QUOTATION : BookingMethod.INSTANT_BOOKING)
                : request.bookingMethod();
        if (requiresQuote && method == BookingMethod.INSTANT_BOOKING) {
            throw new ConflictException("This service requires a quotation or inspection before booking confirmation.");
        }

        // Compute authoritative price & additional fees server-side
        var latestPricing = pricingVersions
                .findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(service.getId(), LocalDate.now())
                .orElse(null);
        BigDecimal baseValue = latestPricing != null
                ? (latestPricing.getStartingPrice() == null ? latestPricing.getDefaultPrice() : latestPricing.getStartingPrice())
                : (service.getStartingPrice() == null ? BigDecimal.ZERO : service.getStartingPrice());
        if (requiresQuote) baseValue = BigDecimal.ZERO;

        BigDecimal additionalFees = BigDecimal.ZERO;
        if (latestPricing != null && latestPricing.getAdditionalCharges() != null) {
            for (var charge : latestPricing.getAdditionalCharges()) {
                if (charge != null && charge.getAmount() != null) {
                    additionalFees = additionalFees.add(charge.getAmount());
                }
            }
        }
        boolean urgent = Boolean.TRUE.equals(request.urgent());
        Booking booking = new Booking(reference(), customerId, null, service.getId(), location.getId(),
                request.serviceAddress().trim(), request.scheduledAt(), baseValue.add(additionalFees), BookingStatus.PENDING);
        booking.applyRequestDetails(method, request.addressLabel(), request.problemTitle(),
                request.problemDescription(), request.specialInstructions(),
                request.alternativeScheduledAt(), urgent, additionalFees);
        booking = bookings.save(booking);

        String note = method == BookingMethod.REQUEST_QUOTATION
                ? "Customer requested a quotation."
                : "Customer submitted an instant booking request.";
        history.save(new BookingStatusHistory(booking.getId(), null, BookingStatus.PENDING,
                note, customerId, "CUSTOMER"));

        notifications.save(new NotificationDelivery(
                customerId,
                NotificationEvent.BOOKING_CREATED,
                NotificationChannel.IN_APP,
                NotificationDeliveryStatus.QUEUED,
                booking.getBookingReference(),
                null
        ));
        return view(booking);
    }

    public List<BookingView> customerBookings(UUID customerId) {
        requireRole(customerId, Role.CUSTOMER);
        return views(bookings.findByCustomerIdOrderByScheduledAtDesc(customerId));
    }

    public List<BookingStatusHistory> customerHistory(UUID customerId, UUID bookingId) {
        requireRole(customerId, Role.CUSTOMER);
        Booking booking = bookings.findById(bookingId)
                .filter(item -> item.getCustomerId().equals(customerId))
                .orElseThrow(() -> new NotFoundException("Booking not found."));
        return history.findByBookingIdOrderByOccurredAtDesc(booking.getId());
    }

    public List<BookingView> providerRequests(UUID providerId) {
        requireRole(providerId, Role.PROVIDER);
        return views(bookings.findByProviderIdOrderByScheduledAtDesc(providerId));
    }

    public List<BookingView> availableRequests(UUID providerId) {
        requireRole(providerId, Role.PROVIDER);
        Instant now = Instant.now();
        List<Booking> pending = bookings.findByStatusOrderByScheduledAtAsc(BookingStatus.PENDING).stream()
                .filter(item -> item.getRequestExpiresAt() == null || item.getRequestExpiresAt().isAfter(now))
                .toList();
        if (pending.isEmpty()) return List.of();

        // Preload provider scope in 3 single queries instead of 4+ queries per pending booking.
        Set<UUID> availableLocationIds = providerAreas.findByProviderIdAndAvailableTrue(providerId).stream()
                .map(ProviderAreaAvailability::getLocationId)
                .collect(java.util.stream.Collectors.toSet());
        if (availableLocationIds.isEmpty()) return List.of();

        Set<UUID> approvedServiceIds = capabilities.findByProviderIdOrderByUpdatedAtDesc(providerId).stream()
                .filter(c -> c.getStatus() == ProviderCapabilityStatus.APPROVED && c.isEnabled())
                .map(c -> c.getServiceId())
                .collect(java.util.stream.Collectors.toSet());
        if (approvedServiceIds.isEmpty()) return List.of();

        Set<UUID> declinedBookingIds = declines.findByProviderId(providerId).stream()
                .map(ProviderBookingDecline::getBookingId)
                .collect(java.util.stream.Collectors.toSet());

        List<Booking> prefiltered = pending.stream()
                .filter(item -> availableLocationIds.contains(item.getLocationId()))
                .filter(item -> approvedServiceIds.contains(item.getServiceId()))
                .filter(item -> !declinedBookingIds.contains(item.getId()))
                .toList();
        if (prefiltered.isEmpty()) return List.of();

        Map<UUID, LocationNode> locationCache = new HashMap<>();
        locations.findAllById(prefiltered.stream().map(Booking::getLocationId).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()))
                .forEach(loc -> locationCache.put(loc.getId(), loc));

        List<Booking> matched = prefiltered.stream()
                .filter(item -> isCovered(locationCache.get(item.getLocationId())))
                .filter(item -> availability.isAvailable(providerId, item))
                .limit(50)
                .toList();
        return views(matched).stream().map(full -> new BookingView(
                full.id(), full.bookingReference(), null, null, null, null, null, null,
                full.serviceId(), full.serviceName(), full.locationId(), full.locationName(), null,
                full.scheduledAt(), full.bookingValue(), full.status(), full.delayed(), null, null,
                full.createdAt(), full.updatedAt(), full.specialInstructions(), full.problemTitle(),
                full.problemDescription(), full.requestExpiresAt(), full.bookingMethod())).toList();
    }

    @Transactional
    public void declineRequest(UUID providerId, UUID bookingId, ProviderBookingDeclineRequest request, String remoteAddress) {
        requireRole(providerId, Role.PROVIDER);
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking not found."));
        if (booking.getStatus() != BookingStatus.PENDING || booking.getRequestExpiresAt() != null
                && !booking.getRequestExpiresAt().isAfter(Instant.now()) || !isProviderAvailable(providerId, booking))
            throw new ConflictException("This request is no longer available to your account.");
        if (declines.existsByProviderIdAndBookingId(providerId, bookingId))
            throw new ConflictException("You have already declined this request.");
        declines.save(new ProviderBookingDecline(providerId, bookingId, request.reason().trim()));
        audits.save(new AdminAuditRecord(providerId, "PROVIDER_REQUEST_DECLINED", "BOOKING", booking.getBookingReference(),
                BookingStatus.PENDING.name(), request.reason().trim(), remoteAddress));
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
                if (previous != BookingStatus.PENDING || booking.getRequestExpiresAt() != null
                        && !booking.getRequestExpiresAt().isAfter(Instant.now()) || !isProviderAvailable(actorId, booking))
                    throw new ConflictException("This request is not available to this provider.");
                availability.requireAvailable(actorId, booking);
                booking.assignProvider(actorId);
                next = BookingStatus.PROVIDER_ASSIGNED;
            } else {
                if (!actorId.equals(booking.getProviderId())) throw new NotFoundException("Booking not found.");
                boolean valid = (previous == BookingStatus.CONFIRMED && next == BookingStatus.PROVIDER_ON_THE_WAY)
                        || (previous == BookingStatus.PROVIDER_ON_THE_WAY && next == BookingStatus.ARRIVED)
                        || (previous == BookingStatus.ARRIVED && next == BookingStatus.IN_PROGRESS
                            && evidence.exists(bookingId, BookingEvidenceStage.BEFORE_SERVICE))
                        || (previous == BookingStatus.IN_PROGRESS && next == BookingStatus.COMPLETED
                            && evidence.exists(bookingId, BookingEvidenceStage.AFTER_SERVICE)
                            && jobUpdates.existsByBookingIdAndProviderIdAndTypeAndStatus(bookingId, actorId,
                                    ProviderJobUpdateType.COMPLETION_NOTE, ProviderJobUpdateStatus.RECORDED))
                        || (previous == BookingStatus.PROVIDER_ASSIGNED && next == BookingStatus.REJECTED);
                if (!valid) throw new ConflictException("This provider update is not available in the current status.");
            }
        } else {
            throw new ConflictException("Use the audited administrator override for this booking action.");
        }
        if (previous != next) booking.changeStatus(next, reason);
        booking = bookings.save(booking);
        history.save(new BookingStatusHistory(booking.getId(), previous, next, reason, actorId, actor.getRole().name()));
        if (next == BookingStatus.CANCELLED || next == BookingStatus.DISPUTED)
            audits.save(new AdminAuditRecord(actorId, "BOOKING_" + next.name(), "BOOKING", booking.getBookingReference(),
                    previous.name(), next.name() + "; reason=" + reason, null));
        return view(booking);
    }

    private boolean isProviderAvailable(UUID providerId, Booking booking) {
        if (!isCovered(locations.findById(booking.getLocationId()).orElse(null))) return false;
        boolean areaAvailable = providerAreas.findByProviderIdAndLocationId(providerId, booking.getLocationId())
                .filter(ProviderAreaAvailability::isAvailable).isPresent();
        boolean serviceApproved = capabilities.findByProviderIdAndServiceId(providerId, booking.getServiceId())
                .filter(capability -> capability.getStatus() == ProviderCapabilityStatus.APPROVED && capability.isEnabled()).isPresent();
        return areaAvailable && serviceApproved && availability.isAvailable(providerId, booking);
    }
    private boolean isCovered(LocationNode location) {
        if (location == null || !location.isActive()) return false;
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
    private List<BookingView> views(List<Booking> list) {
        if (list.isEmpty()) return List.of();
        Set<UUID> userIds = new java.util.HashSet<>();
        Set<UUID> serviceIds = new java.util.HashSet<>();
        Set<UUID> locationIds = new java.util.HashSet<>();
        for (Booking b : list) {
            if (b.getCustomerId() != null) userIds.add(b.getCustomerId());
            if (b.getProviderId() != null) userIds.add(b.getProviderId());
            if (b.getServiceId() != null) serviceIds.add(b.getServiceId());
            if (b.getLocationId() != null) locationIds.add(b.getLocationId());
        }
        Map<UUID, String> names = new HashMap<>();
        if (!userIds.isEmpty()) {
            users.findAllById(userIds).forEach(user -> names.put(user.getId(), user.getFullName()));
        }
        Map<UUID, String> serviceNames = new HashMap<>();
        if (!serviceIds.isEmpty()) {
            services.findAllById(serviceIds).forEach(svc -> serviceNames.put(svc.getId(), svc.getName()));
        }
        Map<UUID, String> locationNames = new HashMap<>();
        if (!locationIds.isEmpty()) {
            locations.findAllById(locationIds).forEach(loc -> locationNames.put(loc.getId(), loc.getName()));
        }
        Instant now = Instant.now();
        return list.stream().map(booking -> {
            boolean delayed = booking.getScheduledAt().isBefore(now) && LIVE_PROVIDER_BOOKINGS.contains(booking.getStatus());
            return new BookingView(booking.getId(), booking.getBookingReference(), booking.getCustomerId(), names.get(booking.getCustomerId()), null,
                    booking.getProviderId(), names.get(booking.getProviderId()), null, booking.getServiceId(), serviceNames.get(booking.getServiceId()),
                    booking.getLocationId(), locationNames.get(booking.getLocationId()), booking.getServiceAddress(), booking.getScheduledAt(), booking.getBookingValue(),
                    booking.getStatus(), delayed, booking.getCancellationReason(), booking.getDisputeSummary(), booking.getCreatedAt(), booking.getUpdatedAt(), booking.getSpecialInstructions(),
                    booking.getProblemTitle(), booking.getProblemDescription(), booking.getRequestExpiresAt(), booking.getBookingMethod());
        }).toList();
    }

    private BookingView view(Booking booking) {
        return views(List.of(booking)).get(0);
    }
    private String reference() { return "BB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase(); }
}
