package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.application.BookingManagementService;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.bashabondhu.workspace.service_manager.ServiceManagerOperationsViews.*;

@Service
public class ServiceManagerOperationsService {
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Dhaka");
    private final ManagerProfileRepository profiles;
    private final BookingRepository bookings;
    private final LocationRepository locations;
    private final ServiceCategoryRepository categories;
    private final ServiceOfferingRepository services;
    private final UserAccountRepository users;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final CustomerReviewRepository reviews;
    private final DisputeCaseRepository disputes;
    private final AdminAuditRepository audits;
    private final BookingManagementService bookingManagement;
    private final MongoTemplate mongo;

    public ServiceManagerOperationsService(ManagerProfileRepository profiles, BookingRepository bookings,
            LocationRepository locations, ServiceCategoryRepository categories, ServiceOfferingRepository services,
            UserAccountRepository users, ProviderServiceCapabilityRepository capabilities,
            ProviderAreaAvailabilityRepository providerAreas, CustomerReviewRepository reviews,
            DisputeCaseRepository disputes, AdminAuditRepository audits, BookingManagementService bookingManagement,
            MongoTemplate mongo) {
        this.profiles = profiles; this.bookings = bookings; this.locations = locations; this.categories = categories;
        this.services = services; this.users = users; this.capabilities = capabilities;
        this.providerAreas = providerAreas; this.reviews = reviews; this.disputes = disputes;
        this.audits = audits; this.bookingManagement = bookingManagement; this.mongo = mongo;
    }

    @Transactional(readOnly = true)
    public Page<BookingRow> bookings(UUID managerId, String reference, LocalDate from, LocalDate to,
            String categorySlug, UUID providerId, BookingStatus status, Boolean delayed, Pageable pageable) {
        Scope scope = scope(managerId, ManagerPermission.BOOKINGS_VIEW);
        if (scope.locations().isEmpty() || scope.serviceIds().isEmpty()) return Page.empty(pageable);
        if (categorySlug != null && !categorySlug.isBlank()
                && !scope.categorySlugs().contains(categorySlug.trim().toLowerCase(Locale.ROOT))) return Page.empty(pageable);
        List<Criteria> terms = new ArrayList<>();
        terms.add(Criteria.where("location_id").in(scope.locations()));
        if (!scope.serviceIds().isEmpty()) terms.add(Criteria.where("service_id").in(scope.serviceIds()));
        if (categorySlug != null && !categorySlug.isBlank()) {
            Set<UUID> matching = scope.serviceIdsByCategory().getOrDefault(categorySlug.trim().toLowerCase(Locale.ROOT), Set.of());
            if (matching.isEmpty()) return Page.empty(pageable);
            terms.add(Criteria.where("service_id").in(matching));
        }
        if (reference != null && !reference.isBlank()) {
            terms.add(Criteria.where("booking_reference").regex(Pattern.quote(reference.trim()), "i"));
        }
        if (providerId != null) terms.add(Criteria.where("provider_id").is(providerId));
        if (status != null) terms.add(Criteria.where("status").is(status));
        if (from != null) terms.add(Criteria.where("scheduled_at").gte(from.atStartOfDay(DISPLAY_ZONE).toInstant()));
        if (to != null) terms.add(Criteria.where("scheduled_at").lt(to.plusDays(1).atStartOfDay(DISPLAY_ZONE).toInstant()));
        if (Boolean.TRUE.equals(delayed)) {
            terms.add(Criteria.where("scheduled_at").lt(Instant.now()));
            terms.add(Criteria.where("status").in(BookingStatus.PENDING, BookingStatus.CONFIRMED,
                    BookingStatus.PROVIDER_ASSIGNED, BookingStatus.PROVIDER_ON_THE_WAY,
                    BookingStatus.ARRIVED, BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE));
        }
        Query mongoQuery = new Query(new Criteria().andOperator(terms));
        long total = mongo.count(mongoQuery, Booking.class);
        mongoQuery.with(pageable);
        List<Booking> rows = mongo.find(mongoQuery, Booking.class);
        Page<Booking> result = PageableExecutionUtils.getPage(rows, pageable, () -> total);
        return result.map(row -> bookingRow(row, scope));
    }

    @Transactional(readOnly = true)
    public BookingRow bookingDetail(UUID managerId, UUID bookingId) {
        Scope scope = scope(managerId, ManagerPermission.BOOKINGS_VIEW);
        Booking booking = bookings.findById(bookingId).filter(row -> inScope(row, scope))
                .orElseThrow(() -> new NotFoundException("Booking not found in your assigned scope."));
        return bookingRow(booking, scope);
    }

    @Transactional
    public com.bashabondhu.booking.api.BookingAdminNoteView addBookingNote(UUID managerId, UUID bookingId,
            com.bashabondhu.booking.api.BookingAdminNoteRequest request, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.BOOKINGS_MANAGE);
        if (bookings.findById(bookingId).filter(row -> inScope(row, scope)).isEmpty())
            throw new NotFoundException("Booking not found in your assigned scope.");
        return bookingManagement.addNote(managerId, bookingId, request, remoteAddress);
    }

    @Transactional
    public void escalateBooking(UUID managerId, UUID bookingId, String reason, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.BOOKING_ESCALATE);
        Booking booking = bookings.findById(bookingId).filter(row -> inScope(row, scope))
                .orElseThrow(() -> new NotFoundException("Booking not found in your assigned scope."));
        audits.save(new AdminAuditRecord(managerId, "MANAGER_BOOKING_ESCALATED", "BOOKING", bookingId.toString(),
                null, "reference=" + booking.getBookingReference() + "; reason=" + reason.trim(), remoteAddress));
    }

    @Transactional
    public void recommendProviderReview(UUID managerId, UUID providerId, String reason, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.PROVIDER_REVIEW_RECOMMEND);
        requireScopedProvider(providerId, scope);
        audits.save(new AdminAuditRecord(managerId, "MANAGER_PROVIDER_REVIEW_RECOMMENDED", "PROVIDER", providerId.toString(),
                null, reason.trim(), remoteAddress));
    }

    @Transactional
    public void escalateProviderMisconduct(UUID managerId, UUID providerId, String reason, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.PROVIDER_MISCONDUCT_ESCALATE);
        requireScopedProvider(providerId, scope);
        audits.save(new AdminAuditRecord(managerId, "MANAGER_PROVIDER_MISCONDUCT_ESCALATED", "PROVIDER", providerId.toString(),
                null, reason.trim(), remoteAddress));
    }

    @Transactional
    public void escalateCustomerPattern(UUID managerId, UUID customerId, String reason, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.CUSTOMER_ABUSE_ESCALATE);
        boolean inAssignedScope = !scope.locations().isEmpty() && !scope.serviceIds().isEmpty()
                && bookings.findByLocationIdInAndServiceIdIn(scope.locations(), scope.serviceIds()).stream()
                        .anyMatch(row -> row.getCustomerId().equals(customerId));
        if (!inAssignedScope || users.findById(customerId).filter(user -> user.getRole() == Role.CUSTOMER).isEmpty())
            throw new NotFoundException("Customer not found in your assigned scope.");
        audits.save(new AdminAuditRecord(managerId, "MANAGER_CUSTOMER_PATTERN_ESCALATED", "CUSTOMER", customerId.toString(),
                null, reason.trim(), remoteAddress));
    }

    private void requireScopedProvider(UUID providerId, Scope scope) {
        if (scope.locations().isEmpty() || scope.serviceIds().isEmpty())
            throw new NotFoundException("Provider not found in your assigned scope.");
        boolean hasApprovedService = capabilities.findByServiceIdInAndStatusAndEnabledTrue(
                scope.serviceIds().stream().toList(), ProviderCapabilityStatus.APPROVED).stream()
                .anyMatch(capability -> capability.getProviderId().equals(providerId));
        boolean servesAssignedArea = providerAreas.findByLocationIdInAndAvailableTrue(scope.locations()).stream()
                .anyMatch(area -> area.getProviderId().equals(providerId));
        if (!hasApprovedService || !servesAssignedArea || users.findById(providerId).filter(user -> user.getRole() == Role.PROVIDER).isEmpty())
            throw new NotFoundException("Provider not found in your assigned scope.");
    }

    @Transactional(readOnly = true)
    public Page<ProviderRow> providers(UUID managerId, String query, AccountStatus status, Pageable pageable) {
        Scope scope = scope(managerId, ManagerPermission.PROVIDERS_VIEW);
        List<UUID> serviceIds = scope.serviceIds().stream().toList();
        if (serviceIds.isEmpty() || scope.locations().isEmpty()) return Page.empty(pageable);
        Set<UUID> serviceProviderIds = capabilities.findByServiceIdInAndStatusAndEnabledTrue(serviceIds, ProviderCapabilityStatus.APPROVED)
                .stream().map(item -> item.getProviderId()).collect(Collectors.toSet());
        List<com.bashabondhu.servicearea.domain.ProviderAreaAvailability> areaRows = providerAreas.findByLocationIdInAndAvailableTrue(scope.locations());
        Set<UUID> scopedProviderIds = areaRows.stream().map(item -> item.getProviderId()).filter(serviceProviderIds::contains).collect(Collectors.toSet());
        List<UserAccount> accounts = users.findAllById(scopedProviderIds).stream().filter(item -> item.getRole() == Role.PROVIDER)
                .filter(item -> status == null || item.getStatus() == status)
                .filter(item -> query == null || query.isBlank() || item.getFullName().toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT)) || item.getId().toString().equalsIgnoreCase(query.trim()))
                .sorted(Comparator.comparing(UserAccount::getFullName, String.CASE_INSENSITIVE_ORDER)).toList();
        List<Booking> scopedBookings = bookings.findByLocationIdInAndServiceIdIn(scope.locations(), serviceIds);
        Map<UUID, Long> completedByProvider = scopedBookings.stream().filter(item -> item.getProviderId() != null)
                .filter(item -> Set.of(BookingStatus.COMPLETED, BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED).contains(item.getStatus()))
                .collect(Collectors.groupingBy(Booking::getProviderId, Collectors.counting()));
        Map<UUID, Set<String>> skillsByProvider = new HashMap<>();
        capabilities.findByServiceIdInAndStatusAndEnabledTrue(serviceIds, ProviderCapabilityStatus.APPROVED).forEach(cap -> {
            ServiceOffering service = services.findById(cap.getServiceId()).orElse(null);
            if (service != null) skillsByProvider.computeIfAbsent(cap.getProviderId(), ignored -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(service.getName());
        });
        Map<UUID, Set<String>> areasByProvider = new HashMap<>();
        areaRows.forEach(area -> locations.findById(area.getLocationId()).ifPresent(location ->
                areasByProvider.computeIfAbsent(area.getProviderId(), ignored -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(location.getName())));
        List<UUID> providerIds = accounts.stream().map(UserAccount::getId).toList();
        Map<UUID, Double> ratings = new HashMap<>();
        (providerIds.isEmpty() ? List.<com.bashabondhu.review.domain.CustomerReview>of()
                : reviews.findByProviderIdInAndVisibility(providerIds, ReviewVisibility.PUBLISHED)).stream()
                .collect(Collectors.groupingBy(com.bashabondhu.review.domain.CustomerReview::getProviderId))
                .forEach((id, rows) -> ratings.put(id, rows.stream().mapToInt(com.bashabondhu.review.domain.CustomerReview::getRating).average().orElse(0)));
        List<Booking> providerBookings = scopedBookings.stream().filter(item -> item.getProviderId() != null).toList();
        Set<UUID> providerBookingIds = providerBookings.stream().map(Booking::getId).collect(Collectors.toSet());
        Map<UUID, Long> complaints = (providerBookingIds.isEmpty()
                ? List.<com.bashabondhu.dispute.domain.DisputeCase>of() : disputes.findByBookingIdIn(providerBookingIds)).stream()
                .filter(item -> item.getStatus() != DisputeStatus.RESOLVED && item.getStatus() != DisputeStatus.CLOSED)
                .filter(item -> item.getProviderId() != null)
                .collect(Collectors.groupingBy(com.bashabondhu.dispute.domain.DisputeCase::getProviderId, Collectors.counting()));
        List<ProviderRow> rows = accounts.stream().map(user -> new ProviderRow(user.getId(), user.getFullName(), user.getStatus(),
                List.copyOf(skillsByProvider.getOrDefault(user.getId(), Set.of())), List.copyOf(areasByProvider.getOrDefault(user.getId(), Set.of())),
                completedByProvider.getOrDefault(user.getId(), 0L), ratings.getOrDefault(user.getId(), 0.0), complaints.getOrDefault(user.getId(), 0L))).toList();
        return page(rows, pageable);
    }

    @Transactional(readOnly = true)
    public Page<CustomerRow> customers(UUID managerId, String query, Pageable pageable) {
        Scope scope = scope(managerId, ManagerPermission.CUSTOMERS_VIEW);
        if (scope.locations().isEmpty() || scope.serviceIds().isEmpty()) return Page.empty(pageable);
        List<Booking> scoped = bookings.findByLocationIdInAndServiceIdIn(scope.locations(), scope.serviceIds());
        Map<UUID, List<Booking>> byCustomer = scoped.stream().collect(Collectors.groupingBy(Booking::getCustomerId));
        Map<UUID, UserAccount> accounts = users.findAllById(byCustomer.keySet()).stream().collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        String search = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<CustomerRow> rows = byCustomer.entrySet().stream().map(entry -> {
            UserAccount account = accounts.get(entry.getKey());
            return account == null || account.getRole() != Role.CUSTOMER ? null : new CustomerRow(entry.getKey(), account.getFullName(),
                    entry.getValue().size(), entry.getValue().stream().filter(item -> item.getStatus() == BookingStatus.CANCELLED).count());
        }).filter(Objects::nonNull).filter(row -> search.isBlank() || row.name().toLowerCase(Locale.ROOT).contains(search) || row.id().toString().equalsIgnoreCase(search))
                .sorted(Comparator.comparing(CustomerRow::name, String.CASE_INSENSITIVE_ORDER)).toList();
        return page(rows, pageable);
    }

    @Transactional(readOnly = true)
    public List<CategoryRow> categories(UUID managerId) {
        Scope scope = scope(managerId, ManagerPermission.SERVICES_VIEW);
        List<Booking> scopedBookings = scope.locations().isEmpty() || scope.serviceIds().isEmpty() ? List.of()
                : bookings.findByLocationIdInAndServiceIdIn(scope.locations(), scope.serviceIds());
        Map<String, Long> demand = scopedBookings.stream().map(item -> services.findById(item.getServiceId()).orElse(null))
                .filter(Objects::nonNull).collect(Collectors.groupingBy(item -> item.getCategorySlug().toLowerCase(Locale.ROOT), Collectors.counting()));
        return categories.findAllByOrderByParentIdAscDisplayOrderAscNameAsc().stream()
                .filter(item -> scope.categorySlugs().contains(item.getSlug().toLowerCase(Locale.ROOT)))
                .map(item -> new CategoryRow(item.getId(), item.getParentId(), item.getName(), item.getSlug(), item.getDescription(),
                        item.isActive(), scope.serviceIdsByCategory().getOrDefault(item.getSlug().toLowerCase(Locale.ROOT), Set.of()).size(),
                        demand.getOrDefault(item.getSlug().toLowerCase(Locale.ROOT), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public Page<ServiceRow> services(UUID managerId, String categorySlug, String query, Pageable pageable) {
        Scope scope = scope(managerId, ManagerPermission.SERVICES_VIEW);
        String category = categorySlug == null ? "" : categorySlug.trim().toLowerCase(Locale.ROOT);
        if (!category.isBlank() && !scope.categorySlugs().contains(category)) return Page.empty(pageable);
        if (scope.categorySlugs().isEmpty()) return Page.empty(pageable);
        List<Criteria> terms = new ArrayList<>();
        terms.add(Criteria.where("category_slug").in(scope.categorySlugs()));
        if (!category.isBlank()) terms.add(Criteria.where("category_slug").is(category));
        if (query != null && !query.isBlank()) {
            terms.add(Criteria.where("name").regex(Pattern.quote(query.trim()), "i"));
        }
        Query mongoQuery = new Query(new Criteria().andOperator(terms));
        long total = mongo.count(mongoQuery, ServiceOffering.class);
        mongoQuery.with(pageable);
        List<ServiceOffering> rows = mongo.find(mongoQuery, ServiceOffering.class);
        Map<UUID, Long> demand = new HashMap<>();
        if (!scope.locations().isEmpty() && !scope.serviceIds().isEmpty()) bookings.findByLocationIdInAndServiceIdIn(scope.locations(), scope.serviceIds())
                .forEach(item -> demand.merge(item.getServiceId(), 1L, Long::sum));
        return PageableExecutionUtils.getPage(rows, pageable, () -> total).map(item -> new ServiceRow(item.getId(), item.getCategorySlug(), item.getName(),
                item.getDescription(), item.getPricingMethod(), item.getStartingPrice(), item.getEstimatedMinutes(), item.isActive(), demand.getOrDefault(item.getId(), 0L)));
    }

    @Transactional
    public ServiceRow updateServiceDescription(UUID managerId, UUID serviceId, String description, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.SERVICE_DESCRIPTION_UPDATE);
        ServiceOffering service = services.findById(serviceId).filter(item -> scope.categorySlugs().contains(item.getCategorySlug().toLowerCase(Locale.ROOT)))
                .orElseThrow(() -> new NotFoundException("Service not found in your assigned category scope."));
        String old = service.getDescription();
        service.updateDescription(description);
        services.save(service);
        if (!Objects.equals(old, service.getDescription())) audits.save(new AdminAuditRecord(managerId, "MANAGER_SERVICE_DESCRIPTION_UPDATED",
                "SERVICE", serviceId.toString(), old, service.getDescription(), remoteAddress));
        return new ServiceRow(service.getId(), service.getCategorySlug(), service.getName(), service.getDescription(),
                service.getPricingMethod(), service.getStartingPrice(), service.getEstimatedMinutes(), service.isActive(), 0);
    }

    @Transactional
    public void suggestService(UUID managerId, String categorySlug, String name, String description, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.SERVICE_SUGGEST);
        String category = categorySlug.trim().toLowerCase(Locale.ROOT);
        if (!scope.categorySlugs().contains(category)) throw new AccessDeniedException("The selected category is outside your assigned scope.");
        audits.save(new AdminAuditRecord(managerId, "MANAGER_SERVICE_SUGGESTED", "SERVICE_REQUEST", category,
                null, "name=" + name.trim() + "; description=" + description.trim(), remoteAddress));
    }

    @Transactional
    public void requestServiceActivation(UUID managerId, UUID serviceId, String reason, String remoteAddress) {
        Scope scope = scope(managerId, ManagerPermission.SERVICE_ACTIVATION_REQUEST);
        ServiceOffering service = services.findById(serviceId).filter(item -> scope.categorySlugs().contains(item.getCategorySlug().toLowerCase(Locale.ROOT)))
                .orElseThrow(() -> new NotFoundException("Service not found in your assigned category scope."));
        if (service.isActive()) throw new IllegalStateException("This service is already active.");
        audits.save(new AdminAuditRecord(managerId, "MANAGER_SERVICE_ACTIVATION_REQUESTED", "SERVICE", serviceId.toString(),
                "false", "reason=" + reason.trim(), remoteAddress));
    }

    private BookingRow bookingRow(Booking booking, Scope scope) {
        UserAccount customer = users.findById(booking.getCustomerId()).orElse(null);
        UserAccount provider = booking.getProviderId() == null ? null : users.findById(booking.getProviderId()).orElse(null);
        ServiceOffering service = services.findById(booking.getServiceId()).orElse(null);
        ServiceCategory category = service == null ? null : categories.findBySlugIgnoreCase(service.getCategorySlug()).orElse(null);
        LocationNode location = locations.findById(booking.getLocationId()).orElse(null);
        boolean delayed = booking.getScheduledAt().isBefore(java.time.Instant.now()) && !Set.of(BookingStatus.COMPLETED,
                BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED, BookingStatus.CANCELLED, BookingStatus.REJECTED,
                BookingStatus.EXPIRED, BookingStatus.DISPUTED).contains(booking.getStatus());
        return new BookingRow(booking.getId(), booking.getBookingReference(), service == null ? "Unavailable service" : service.getName(),
                category == null ? null : category.getName(), customer == null ? "Customer" : customer.getFullName(),
                provider == null ? null : provider.getFullName(), booking.getProviderId(), location == null ? null : location.getName(),
                booking.getScheduledAt(), booking.getBookingValue(), booking.getStatus(), delayed, booking.getProblemTitle(),
                booking.getProblemDescription(), booking.getSpecialInstructions(), booking.getCancellationReason(), booking.getRequestExpiresAt());
    }

    private boolean inScope(Booking booking, Scope scope) {
        return scope.locations().contains(booking.getLocationId()) && scope.serviceIds().contains(booking.getServiceId());
    }

    private Scope scope(UUID managerId, ManagerPermission required) {
        ManagerProfile profile = profiles.findById(managerId).orElseThrow(() -> new AccessDeniedException("Manager assignments are not configured."));
        if (!profile.getPermissions().contains(required)) throw new AccessDeniedException("Your manager account does not have permission for this action.");
        Set<String> assigned = profile.getCategorySlugs().stream().map(item -> item.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<ServiceCategory> allCategories = categories.findAllByOrderByParentIdAscDisplayOrderAscNameAsc();
        Map<UUID, ServiceCategory> categoriesById = allCategories.stream().collect(Collectors.toMap(ServiceCategory::getId, Function.identity()));
        Set<String> scopedCategories = allCategories.stream().filter(item -> assigned.contains(item.getSlug().toLowerCase(Locale.ROOT))
                || (item.getParentId() != null && Optional.ofNullable(categoriesById.get(item.getParentId()))
                    .map(parent -> assigned.contains(parent.getSlug().toLowerCase(Locale.ROOT))).orElse(false)))
                .map(item -> item.getSlug().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<LocationNode> allLocations = locations.findAll();
        Map<UUID, LocationNode> locationById = allLocations.stream().collect(Collectors.toMap(LocationNode::getId, Function.identity()));
        Set<UUID> divisions = allLocations.stream().filter(item -> item.getLevel() == LocationLevel.DIVISION)
                .filter(item -> profile.getRegions().stream().anyMatch(code -> code.equalsIgnoreCase(item.getCode())))
                .map(LocationNode::getId).collect(Collectors.toSet());
        Set<UUID> scopedLocations = allLocations.stream().filter(item -> belongsToDivision(item, divisions, locationById))
                .map(LocationNode::getId).collect(Collectors.toSet());
        Map<String, Set<UUID>> servicesByCategory = new HashMap<>();
        List<ServiceOffering> scopedServices = services.findAll().stream()
                .filter(item -> scopedCategories.contains(item.getCategorySlug().toLowerCase(Locale.ROOT))).toList();
        scopedServices.forEach(item -> servicesByCategory.computeIfAbsent(item.getCategorySlug().toLowerCase(Locale.ROOT), ignored -> new HashSet<>()).add(item.getId()));
        Set<UUID> serviceIds = scopedServices.stream().map(ServiceOffering::getId).collect(Collectors.toSet());
        return new Scope(scopedCategories, scopedLocations, serviceIds, servicesByCategory);
    }

    private boolean belongsToDivision(LocationNode location, Set<UUID> divisions, Map<UUID, LocationNode> byId) {
        LocationNode cursor = location;
        while (cursor != null) {
            if (divisions.contains(cursor.getId())) return true;
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return false;
    }

    private <T> Page<T> page(List<T> rows, Pageable pageable) {
        int from = Math.min((int) pageable.getOffset(), rows.size());
        int to = Math.min(from + pageable.getPageSize(), rows.size());
        return new PageImpl<>(rows.subList(from, to), pageable, rows.size());
    }

    private record Scope(Set<String> categorySlugs, Set<UUID> locations, Set<UUID> serviceIds,
            Map<String, Set<UUID>> serviceIdsByCategory) {}
}
