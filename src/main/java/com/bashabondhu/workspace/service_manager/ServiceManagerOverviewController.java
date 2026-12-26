package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/service-manager/overview")
@PreAuthorize("hasRole('SERVICE_MANAGER')")
public class ServiceManagerOverviewController {
    private static final Set<BookingStatus> ACTIVE = Set.of(BookingStatus.CONFIRMED,
            BookingStatus.PROVIDER_ASSIGNED, BookingStatus.PROVIDER_ON_THE_WAY,
            BookingStatus.ARRIVED, BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE);
    private static final Set<BookingStatus> COMPLETED = Set.of(BookingStatus.COMPLETED,
            BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED);

    private final ManagerProfileRepository profiles;
    private final BookingRepository bookings;
    private final LocationRepository locations;
    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final UserAccountRepository users;
    private final DisputeCaseRepository disputes;
    private final CustomerReviewRepository reviews;

    public ServiceManagerOverviewController(ManagerProfileRepository profiles, BookingRepository bookings,
            LocationRepository locations, ServiceOfferingRepository services, ServiceCategoryRepository categories,
            ProviderServiceCapabilityRepository capabilities,
            ServiceAreaCoverageRepository coverages, ProviderAreaAvailabilityRepository providerAreas,
            UserAccountRepository users, DisputeCaseRepository disputes, CustomerReviewRepository reviews) {
        this.profiles = profiles; this.bookings = bookings; this.locations = locations; this.services = services;
        this.categories = categories; this.capabilities = capabilities;
        this.coverages = coverages; this.providerAreas = providerAreas; this.users = users;
        this.disputes = disputes; this.reviews = reviews;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Overview overview(@AuthenticationPrincipal UUID managerId) {
        var profile = profiles.findById(managerId).orElse(null);
        Set<String> regionCodes = profile == null ? Set.of() : profile.getRegions().stream()
                .map(code -> code.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
        Set<String> categorySlugs = profile == null ? Set.of() : profile.getCategorySlugs().stream()
                .map(slug -> slug.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<LocationNode> allLocations = locations.findAll();
        Map<UUID, LocationNode> locationsById = allLocations.stream().collect(Collectors.toMap(LocationNode::getId, item -> item));
        Set<UUID> divisionIds = allLocations.stream().filter(item -> item.getLevel() == LocationLevel.DIVISION)
                .filter(item -> regionCodes.contains(item.getCode().toUpperCase(Locale.ROOT)))
                .map(LocationNode::getId).collect(Collectors.toSet());
        List<String> divisionNames = allLocations.stream().filter(item -> divisionIds.contains(item.getId()))
                .map(LocationNode::getName).sorted().toList();
        List<String> assignedCategoryNames = categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc()
                .stream().filter(item -> categorySlugs.contains(item.getSlug().toLowerCase(Locale.ROOT)))
                .map(com.bashabondhu.catalog.domain.ServiceCategory::getName).sorted().toList();
        Set<UUID> locationIds = allLocations.stream().filter(item -> belongsToDivision(item, divisionIds, locationsById))
                .map(LocationNode::getId).collect(Collectors.toSet());
        Set<UUID> serviceIds = services.findAll().stream().filter(ServiceOffering::isActive)
                .filter(item -> categorySlugs.contains(item.getCategorySlug().toLowerCase(Locale.ROOT)))
                .map(ServiceOffering::getId).collect(Collectors.toSet());
        List<Booking> scoped = locationIds.isEmpty() || serviceIds.isEmpty() ? List.of()
                : bookings.findByLocationIdInAndServiceIdIn(locationIds, serviceIds);

        Set<UUID> bookingIds = scoped.stream().map(Booking::getId).collect(Collectors.toSet());
        Set<UUID> customerIds = scoped.stream().map(Booking::getCustomerId).collect(Collectors.toSet());
        Set<UUID> providersByArea = locationIds.isEmpty() ? Set.of() : providerAreas
                .findByLocationIdInAndAvailableTrue(locationIds).stream().map(ProviderAreaAvailability::getProviderId)
                .collect(Collectors.toSet());
        Set<UUID> providersByService = serviceIds.isEmpty() ? Set.of() : capabilities
                .findByServiceIdInAndStatusAndEnabledTrue(serviceIds, ProviderCapabilityStatus.APPROVED).stream()
                .map(com.bashabondhu.provider.domain.ProviderServiceCapability::getProviderId).collect(Collectors.toSet());
        Set<UUID> providerIds = providersByArea.stream().filter(providersByService::contains).collect(Collectors.toSet());
        List<ServiceAreaCoverage> managerCoverage = coverages.findByManagerId(managerId).stream()
                .filter(item -> managerId.equals(item.getManagerId()) && locationIds.contains(item.getLocationId())).toList();
        List<com.bashabondhu.auth.domain.UserAccount> scopedProviders = users.findAllById(providerIds);
        long activeProviders = scopedProviders.stream().filter(user -> user.getRole() == Role.PROVIDER
                && user.getStatus() == AccountStatus.ACTIVE).count();
        long pendingVerification = scopedProviders.stream().filter(user -> user.getRole() == Role.PROVIDER
                && user.getStatus() == AccountStatus.PENDING_VERIFICATION).count();
        long openComplaints = bookingIds.isEmpty() ? 0 : disputes.findByBookingIdIn(bookingIds).stream()
                .filter(item -> item.getStatus() != DisputeStatus.RESOLVED && item.getStatus() != DisputeStatus.CLOSED)
                .filter(item -> item.getKind().name().equals("COMPLAINT")).count();
        List<com.bashabondhu.review.domain.CustomerReview> scopedReviews = providerIds.isEmpty() ? List.of()
                : reviews.findByProviderIdInAndVisibility(providerIds, ReviewVisibility.PUBLISHED);
        double rating = scopedReviews.stream()
                .mapToInt(item -> item.getRating()).average().orElse(0);

        Map<String, Long> demand = new LinkedHashMap<>();
        for (String code : regionCodes) {
            LocationNode division = allLocations.stream().filter(item -> item.getLevel() == LocationLevel.DIVISION
                    && item.getCode().equalsIgnoreCase(code)).findFirst().orElse(null);
            if (division != null) demand.put(division.getName(), scoped.stream()
                    .filter(booking -> belongsToDivision(locationsById.get(booking.getLocationId()),
                            Set.of(division.getId()), locationsById)).count());
        }
        List<MonthValue> trend = monthlyTrend(scoped);
        Map<UUID, ServiceOffering> serviceById = services.findAll().stream()
                .collect(Collectors.toMap(ServiceOffering::getId, item -> item, (first, ignored) -> first));
        Map<String, ServiceCategory> categoryBySlug = categories.findAll().stream()
                .collect(Collectors.toMap(item -> item.getSlug().toLowerCase(Locale.ROOT), item -> item, (first, ignored) -> first));
        Map<String, Long> categoryDemand = scoped.stream().map(item -> serviceById.get(item.getServiceId()))
                .filter(Objects::nonNull).collect(Collectors.groupingBy(item -> Optional.ofNullable(
                        categoryBySlug.get(item.getCategorySlug().toLowerCase(Locale.ROOT)))
                        .map(ServiceCategory::getName).orElse("Other services"), LinkedHashMap::new, Collectors.counting()));
        List<ProviderMetric> providerPerformance = providerIds.stream().map(id -> {
            List<Booking> providerBookings = scoped.stream().filter(item -> id.equals(item.getProviderId())).toList();
            long jobs = providerBookings.stream().filter(item -> COMPLETED.contains(item.getStatus())).count();
            double providerRating = scopedReviews.stream().filter(item -> id.equals(item.getProviderId()))
                    .mapToInt(item -> item.getRating()).average().orElse(0);
            String name = scopedProviders.stream().filter(user -> id.equals(user.getId())).findFirst()
                    .map(com.bashabondhu.auth.domain.UserAccount::getFullName).orElse("Provider");
            return new ProviderMetric(name, jobs, providerRating);
        }).sorted(Comparator.comparingLong(ProviderMetric::completedJobs).reversed()).limit(5).toList();
        long pending = count(scoped, BookingStatus.PENDING);
        long active = scoped.stream().filter(item -> ACTIVE.contains(item.getStatus())).count();
        long completed = scoped.stream().filter(item -> COMPLETED.contains(item.getStatus())).count();
        long cancelled = count(scoped, BookingStatus.CANCELLED);
        return new Overview(divisionNames, assignedCategoryNames, scoped.size(), pending, active, completed,
                cancelled, activeProviders, pendingVerification, customerIds.size(), openComplaints, rating,
                trend, demand, categoryDemand, providerPerformance,
                scoped.isEmpty() ? 0 : Math.round(cancelled * 10000.0 / scoped.size()) / 100.0,
                managerCoverage.stream().filter(item -> item.getStatus() == ServiceCoverageStatus.ACTIVE).count());
    }

    private boolean belongsToDivision(LocationNode location, Set<UUID> divisions, Map<UUID, LocationNode> byId) {
        LocationNode cursor = location;
        while (cursor != null) {
            if (divisions.contains(cursor.getId())) return true;
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return false;
    }

    private long count(List<Booking> rows, BookingStatus status) {
        return rows.stream().filter(item -> item.getStatus() == status).count();
    }

    private List<MonthValue> monthlyTrend(List<Booking> rows) {
        YearMonth current = YearMonth.now(ZoneId.of("Asia/Dhaka"));
        List<MonthValue> result = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            long total = rows.stream().filter(item -> YearMonth.from(item.getCreatedAt().atZone(ZoneId.of("Asia/Dhaka")))
                    .equals(month)).count();
            result.add(new MonthValue(month.toString(), month.atDay(1).getMonth().toString().substring(0, 3), total));
        }
        return result;
    }

    public record MonthValue(String month, String label, long bookings) {}
    public record ProviderMetric(String providerName, long completedJobs, double averageRating) {}
    public record Overview(List<String> assignedDivisions, List<String> assignedCategories,
            long totalBookings, long pendingBookings,
            long activeBookings, long completedBookings, long cancelledBookings, long activeProviders,
            long pendingProviderVerification, long totalCustomers, long openComplaints,
            double averageCustomerRating, List<MonthValue> bookingTrend, Map<String, Long> divisionDemand,
            Map<String, Long> categoryDemand, List<ProviderMetric> providerPerformance,
            double cancellationRatePercent, long activeServiceAreas) {}
}
