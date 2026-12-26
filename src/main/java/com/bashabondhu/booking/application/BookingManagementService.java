package com.bashabondhu.booking.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.api.BookingAdminNoteRequest;
import com.bashabondhu.booking.api.BookingAdminNoteView;
import com.bashabondhu.booking.api.BookingDashboardView;
import com.bashabondhu.booking.api.BookingStatusHistoryView;
import com.bashabondhu.booking.api.BookingStatusOverrideRequest;
import com.bashabondhu.booking.api.BookingView;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingAdminNote;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.BookingStatusHistory;
import com.bashabondhu.booking.persistence.BookingAdminNoteRepository;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingManagementService {
    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository history;
    private final BookingAdminNoteRepository notes;
    private final UserAccountRepository users;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final AdminAuditRepository audits;

    public BookingManagementService(BookingRepository bookings, BookingStatusHistoryRepository history,
            BookingAdminNoteRepository notes, UserAccountRepository users, ServiceOfferingRepository services,
            LocationRepository locations, AdminAuditRepository audits) {
        this.bookings = bookings; this.history = history; this.notes = notes; this.users = users;
        this.services = services; this.locations = locations; this.audits = audits;
    }

    @Transactional(readOnly = true)
    public BookingDashboardView dashboard() {
        return new BookingDashboardView(bookings.count(), bookings.countByStatus(BookingStatus.PENDING),
                bookings.countByStatus(BookingStatus.CONFIRMED), bookings.countByStatusIn(List.of(BookingStatus.PROVIDER_ASSIGNED,
                        BookingStatus.PROVIDER_ON_THE_WAY, BookingStatus.ARRIVED, BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE)),
                bookings.countByStatusIn(List.of(BookingStatus.COMPLETED, BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED)),
                bookings.countByStatus(BookingStatus.CANCELLED),
                bookings.countByStatus(BookingStatus.DISPUTED), bookings.count(delayedSpecification()));
    }

    @Transactional(readOnly = true)
    public Page<BookingView> list(String reference, String customer, String provider, UUID locationId,
            UUID serviceId, BookingStatus status, boolean delayed, Pageable pageable) {
        Set<UUID> customerIds = matchingUserIds(Role.CUSTOMER, customer);
        Set<UUID> providerIds = matchingUserIds(Role.PROVIDER, provider);
        if ((customer != null && !customer.isBlank() && customerIds.isEmpty())
                || (provider != null && !provider.isBlank() && providerIds.isEmpty()))
            return bookings.findAll((root, criteria, builder) -> builder.disjunction(), pageable).map(this::basicView);
        Specification<Booking> filters = (root, criteria, builder) -> {
            List<Predicate> terms = new ArrayList<>();
            if (reference != null && !reference.isBlank())
                terms.add(builder.like(builder.lower(root.get("bookingReference")), "%" + reference.trim().toLowerCase() + "%"));
            if (customerIds != null) terms.add(root.get("customerId").in(customerIds));
            if (providerIds != null) terms.add(root.get("providerId").in(providerIds));
            if (locationId != null) terms.add(builder.equal(root.get("locationId"), locationId));
            if (serviceId != null) terms.add(builder.equal(root.get("serviceId"), serviceId));
            if (status != null) terms.add(builder.equal(root.get("status"), status));
            if (delayed) terms.add(delayedPredicate(root, builder));
            return builder.and(terms.toArray(Predicate[]::new));
        };
        return enrich(bookings.findAll(filters, pageable));
    }

    @Transactional(readOnly = true)
    public BookingView detail(UUID id) {
        return enrich(List.of(requireBooking(id))).getFirst();
    }

    @Transactional(readOnly = true)
    public List<BookingStatusHistoryView> history(UUID id) {
        requireBooking(id);
        return history.findByBookingIdOrderByOccurredAtDesc(id).stream().map(item ->
                new BookingStatusHistoryView(item.getId(), item.getPreviousStatus(), item.getNewStatus(),
                        item.getReason(), item.getChangedBy(), item.getSource(), item.getOccurredAt())).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingAdminNoteView> notes(UUID id) {
        requireBooking(id);
        List<BookingAdminNote> rows = notes.findByBookingIdOrderByCreatedAtDesc(id);
        Map<UUID, String> authors = userNames(rows.stream().map(BookingAdminNote::getAuthorId).collect(java.util.stream.Collectors.toSet()));
        return rows.stream().map(note -> new BookingAdminNoteView(note.getId(), note.getAuthorId(),
                authors.get(note.getAuthorId()), note.getNote(), note.getCreatedAt())).toList();
    }

    @Transactional
    public BookingView overrideStatus(UUID actorId, UUID id, BookingStatusOverrideRequest request, String remoteAddress) {
        Booking booking = requireBooking(id);
        if (booking.getStatus() == request.status()) throw new ConflictException("Booking already has this status.");
        BookingStatus previous = booking.getStatus();
        String reason = request.reason().trim();
        booking.overrideStatus(request.status(), reason);
        history.save(new BookingStatusHistory(id, previous, request.status(), reason, actorId, "ADMIN_OVERRIDE"));
        audits.save(new AdminAuditRecord(actorId, "BOOKING_STATUS_OVERRIDDEN", "BOOKING", booking.getBookingReference(),
                previous.name(), request.status().name() + "; reason=" + reason, remoteAddress));
        return enrich(List.of(booking)).getFirst();
    }

    @Transactional
    public BookingAdminNoteView addNote(UUID actorId, UUID id, BookingAdminNoteRequest request, String remoteAddress) {
        Booking booking = requireBooking(id);
        String noteText = request.note().trim();
        BookingAdminNote note = notes.save(new BookingAdminNote(id, actorId, noteText));
        UserAccount author = users.findById(actorId).orElse(null);
        audits.save(new AdminAuditRecord(actorId, "BOOKING_INVESTIGATION_NOTE_ADDED", "BOOKING",
                booking.getBookingReference(), null, noteText, remoteAddress));
        return new BookingAdminNoteView(note.getId(), actorId, author == null ? null : author.getFullName(),
                note.getNote(), note.getCreatedAt());
    }

    private Set<UUID> matchingUserIds(Role role, String query) {
        if (query == null || query.isBlank()) return null;
        try {
            UUID id = UUID.fromString(query.trim());
            return users.findById(id).filter(user -> user.getRole() == role).map(user -> Set.of(id)).orElse(Set.of());
        } catch (IllegalArgumentException ignored) {
            String pattern = "%" + query.trim().toLowerCase() + "%";
            Specification<UserAccount> filter = (root, criteria, builder) -> builder.and(
                    builder.equal(root.get("role"), role), builder.or(
                            builder.like(builder.lower(root.get("fullName")), pattern),
                            builder.like(builder.lower(root.get("email")), pattern),
                            builder.like(builder.lower(root.get("phone")), pattern)));
            return users.findAll(filter, org.springframework.data.domain.PageRequest.of(0, 500))
                    .stream().map(UserAccount::getId).collect(java.util.stream.Collectors.toSet());
        }
    }

    private Specification<Booking> delayedSpecification() {
        return (root, criteria, builder) -> delayedPredicate(root, builder);
    }

    private Predicate delayedPredicate(jakarta.persistence.criteria.Root<Booking> root,
            jakarta.persistence.criteria.CriteriaBuilder builder) {
        return builder.and(builder.lessThan(root.get("scheduledAt"), Instant.now()),
                root.get("status").in(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.PROVIDER_ASSIGNED,
                        BookingStatus.PROVIDER_ON_THE_WAY, BookingStatus.ARRIVED, BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE));
    }

    private Booking requireBooking(UUID id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found."));
    }

    private Page<BookingView> enrich(Page<Booking> page) {
        List<Booking> rows = page.getContent();
        Set<UUID> accountIds = userIds(rows);
        Map<UUID, String> names = userNames(accountIds);
        Map<UUID, String> emails = userEmails(accountIds);
        Map<UUID, String> serviceNames = serviceNames(rows);
        Map<UUID, String> locationNames = locationNames(rows);
        return page.map(booking -> view(booking, names, emails, serviceNames, locationNames));
    }

    private List<BookingView> enrich(List<Booking> rows) {
        Set<UUID> accountIds = userIds(rows);
        Map<UUID, String> names = userNames(accountIds);
        Map<UUID, String> emails = userEmails(accountIds);
        Map<UUID, String> serviceNames = serviceNames(rows);
        Map<UUID, String> locationNames = locationNames(rows);
        return rows.stream().map(booking -> view(booking, names, emails, serviceNames, locationNames)).toList();
    }

    private Set<UUID> userIds(List<Booking> rows) {
        Set<UUID> ids = new HashSet<>();
        rows.forEach(item -> { ids.add(item.getCustomerId()); if (item.getProviderId() != null) ids.add(item.getProviderId()); });
        return ids;
    }
    private Map<UUID, String> userNames(Set<UUID> ids) {
        Map<UUID, String> result = new HashMap<>();
        if (!ids.isEmpty()) users.findAllById(ids).forEach(user -> result.put(user.getId(), user.getFullName()));
        return result;
    }
    private Map<UUID, String> userEmails(Set<UUID> ids) {
        Map<UUID, String> result = new HashMap<>();
        if (!ids.isEmpty()) users.findAllById(ids).forEach(user -> result.put(user.getId(), user.getEmail()));
        return result;
    }
    private Map<UUID, String> serviceNames(List<Booking> rows) {
        Map<UUID, String> result = new HashMap<>();
        Set<UUID> ids = rows.stream().map(Booking::getServiceId).collect(java.util.stream.Collectors.toSet());
        if (!ids.isEmpty()) services.findAllById(ids).forEach(service -> result.put(service.getId(), service.getName()));
        return result;
    }
    private Map<UUID, String> locationNames(List<Booking> rows) {
        Map<UUID, String> result = new HashMap<>();
        Set<UUID> ids = rows.stream().map(Booking::getLocationId).collect(java.util.stream.Collectors.toSet());
        if (!ids.isEmpty()) locations.findAllById(ids).forEach(location -> result.put(location.getId(), location.getName()));
        return result;
    }
    private BookingView basicView(Booking booking) { return view(booking, Map.of(), Map.of(), Map.of(), Map.of()); }
    private BookingView view(Booking booking, Map<UUID, String> usersById, Map<UUID, String> emails,
            Map<UUID, String> serviceNames,
            Map<UUID, String> locationNames) {
        boolean delayed = booking.getScheduledAt().isBefore(Instant.now())
                && (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED);
        return new BookingView(booking.getId(), booking.getBookingReference(), booking.getCustomerId(),
                usersById.get(booking.getCustomerId()), emails.get(booking.getCustomerId()), booking.getProviderId(),
                booking.getProviderId() == null ? null : usersById.get(booking.getProviderId()),
                booking.getProviderId() == null ? null : emails.get(booking.getProviderId()),
                booking.getServiceId(), serviceNames.get(booking.getServiceId()), booking.getLocationId(),
                locationNames.get(booking.getLocationId()), booking.getServiceAddress(), booking.getScheduledAt(),
                booking.getBookingValue(), booking.getStatus(), delayed, booking.getCancellationReason(),
                booking.getDisputeSummary(), booking.getCreatedAt(), booking.getUpdatedAt(), booking.getSpecialInstructions(),
                booking.getProblemTitle(), booking.getProblemDescription(), booking.getRequestExpiresAt(), booking.getBookingMethod());
    }
}
