package com.bashabondhu.catalog.application;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.api.CatalogListingView;
import com.bashabondhu.catalog.api.CatalogSort;
import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import com.bashabondhu.warranty.persistence.WarrantyPolicyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CatalogListingService {
    private static final Set<BookingStatus> EXCLUDED_POPULARITY_STATUSES = Set.of(
            BookingStatus.CANCELLED, BookingStatus.REJECTED, BookingStatus.EXPIRED);

    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final ServicePricingVersionRepository pricingVersions;
    private final WarrantyPolicyRepository warrantyPolicies;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository areaAvailability;
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final CustomerReviewRepository reviews;

    public CatalogListingService(ServiceOfferingRepository services,
                                 ServiceCategoryRepository categories,
                                 ServicePricingVersionRepository pricingVersions,
                                 WarrantyPolicyRepository warrantyPolicies,
                                 LocationRepository locations,
                                 ServiceAreaCoverageRepository coverages,
                                 ProviderAreaAvailabilityRepository areaAvailability,
                                 UserAccountRepository users,
                                 BookingRepository bookings,
                                 CustomerReviewRepository reviews) {
        this.services = services;
        this.categories = categories;
        this.pricingVersions = pricingVersions;
        this.warrantyPolicies = warrantyPolicies;
        this.locations = locations;
        this.coverages = coverages;
        this.areaAvailability = areaAvailability;
        this.users = users;
        this.bookings = bookings;
        this.reviews = reviews;
    }

    public Page<CatalogListingView> search(String query,
                                           String categorySlug,
                                           String subcategorySlug,
                                           UUID locationId,
                                           boolean availableOnly,
                                           BigDecimal minPrice,
                                           BigDecimal maxPrice,
                                           Double minRating,
                                           CatalogSort sort,
                                           Pageable pageable) {
        List<ServiceCategory> activeCategories = categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc();
        Map<String, ServiceCategory> catBySlug = new HashMap<>();
        Map<UUID, ServiceCategory> catById = new HashMap<>();
        for (ServiceCategory c : activeCategories) {
            catBySlug.put(c.getSlug().toLowerCase(Locale.ROOT), c);
            catById.put(c.getId(), c);
        }

        // Resolve location coverage and available providers
        String coverageStatus = "UNSPECIFIED";
        long availableProvidersCount;
        boolean locationActiveAndCovered = false;
        if (locationId != null) {
            List<LocationNode> activeLocs = locations.findAllByOrderByLevelAscNameAsc().stream()
                    .filter(LocationNode::isActive).toList();
            Map<UUID, LocationNode> locById = activeLocs.stream()
                    .collect(Collectors.toMap(LocationNode::getId, n -> n, (a, b) -> a));
            Map<UUID, ServiceAreaCoverage> covMap = coverages.findAll().stream()
                    .collect(Collectors.toMap(ServiceAreaCoverage::getLocationId, c -> c, (a, b) -> a));
            LocationNode selected = locById.get(locationId);
            if (selected == null) {
                coverageStatus = ServiceCoverageStatus.NOT_AVAILABLE.name();
                availableProvidersCount = 0;
            } else {
                ServiceCoverageStatus resolved = resolveCoverage(selected, locById, covMap);
                coverageStatus = resolved.name();
                locationActiveAndCovered = resolved == ServiceCoverageStatus.ACTIVE;
                Set<UUID> subtree = collectSubtree(selected.getId(), activeLocs);
                Set<UUID> activeProviderIds = users.findByRoleAndStatusOrderByFullNameAsc(Role.PROVIDER, AccountStatus.ACTIVE)
                        .stream().map(u -> u.getId()).collect(Collectors.toSet());
                availableProvidersCount = areaAvailability.findAllByOrderByUpdatedAtDesc().stream()
                        .filter(a -> a.isAvailable() && subtree.contains(a.getLocationId()) && activeProviderIds.contains(a.getProviderId()))
                        .map(ProviderAreaAvailability::getProviderId)
                        .distinct()
                        .count();
            }
        } else {
            availableProvidersCount = users.countByRoleAndStatus(Role.PROVIDER, AccountStatus.ACTIVE);
        }

        LocalDate today = LocalDate.now();
        List<ServiceOffering> activeServices = services.findByActiveTrue(Pageable.unpaged()).getContent();
        List<UUID> activeServiceIds = activeServices.stream().map(ServiceOffering::getId).toList();

        // Read popularity, review summaries, current prices and warranties in
        // batches. Avoid loading every booking/review and issuing several
        // additional SQL queries for each service card.
        Map<UUID, Long> bookingCounts = new HashMap<>();
        bookings.countServiceBookings(EXCLUDED_POPULARITY_STATUSES)
                .forEach(row -> bookingCounts.put(row.getServiceId(), row.getBookingCount()));
        Map<UUID, CustomerReviewRepository.ServiceReviewSummary> reviewsByService = new HashMap<>();
        reviews.summarizeByService(ReviewVisibility.PUBLISHED)
                .forEach(row -> reviewsByService.put(row.getServiceId(), row));
        Map<UUID, BigDecimal> currentPrices = new HashMap<>();
        for (var version : pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(activeServiceIds)) {
            if (!version.getEffectiveFrom().isAfter(today)) {
                currentPrices.putIfAbsent(version.getServiceId(),
                        version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice());
            }
        }
        Map<UUID, com.bashabondhu.warranty.domain.WarrantyPolicy> warrantyByService = new HashMap<>();
        for (var policy : warrantyPolicies.findAllByServiceIdInAndActiveTrueAndEffectiveFromLessThanEqual(activeServiceIds, today)) {
            var current = warrantyByService.get(policy.getServiceId());
            if (current == null || policy.getEffectiveFrom().isAfter(current.getEffectiveFrom())) {
                warrantyByService.put(policy.getServiceId(), policy);
            }
        }

        // Build allowed slug filter for category / subcategory
        String normSub = normalize(subcategorySlug);
        String normCat = normalize(categorySlug);
        Set<String> allowedSlugs = null;
        if (normSub != null) {
            allowedSlugs = Set.of(normSub);
        } else if (normCat != null) {
            allowedSlugs = new HashSet<>();
            allowedSlugs.add(normCat);
            ServiceCategory parent = catBySlug.get(normCat);
            if (parent != null) {
                for (ServiceCategory c : activeCategories) {
                    if (parent.getId().equals(c.getParentId())) {
                        allowedSlugs.add(c.getSlug().toLowerCase(Locale.ROOT));
                    }
                }
            }
        }

        String term = normalize(query);
        boolean bookable = locationId != null && locationActiveAndCovered;

        List<CatalogListingView> all = new ArrayList<>();
        for (ServiceOffering svc : activeServices) {
            String svcSlug = svc.getCategorySlug().toLowerCase(Locale.ROOT);
            if (allowedSlugs != null && !allowedSlugs.contains(svcSlug)) continue;

            ServiceCategory cat = catBySlug.get(svcSlug);
            ServiceCategory parent = (cat != null && cat.getParentId() != null) ? catById.get(cat.getParentId()) : cat;

            if (term != null) {
                String haystack = (svc.getName() + " " + svc.getDescription() + " " + svcSlug + " " +
                        (cat != null ? cat.getName() : "") + " " +
                        (parent != null ? parent.getName() : "")).toLowerCase(Locale.ROOT);
                if (!haystack.contains(term)) continue;
            }

            if (availableOnly && locationId != null && !locationActiveAndCovered) continue;

            BigDecimal effectivePrice = currentPrices.getOrDefault(svc.getId(), svc.getStartingPrice());
            if (svc.getPricingMethod() == PricingMethod.QUOTATION_REQUIRED
                    || svc.getPricingMethod() == PricingMethod.INSPECTION_REQUIRED) {
                effectivePrice = null;
            }

            if (minPrice != null && (effectivePrice == null || effectivePrice.compareTo(minPrice) < 0)) continue;
            if (maxPrice != null && (effectivePrice == null || effectivePrice.compareTo(maxPrice) > 0)) continue;

            var svcReviews = reviewsByService.get(svc.getId());
            Double avgRating = svcReviews == null ? null :
                    Math.round(svcReviews.getAverageRating() * 10.0) / 10.0;
            if (minRating != null && (avgRating == null || avgRating < minRating)) continue;

            var warranty = warrantyByService.get(svc.getId());
            String imageUrl = (cat != null && cat.getImageUrl() != null && !cat.getImageUrl().isBlank())
                    ? cat.getImageUrl()
                    : (parent != null ? parent.getImageUrl() : null);
            String iconKey = (cat != null && cat.getIconKey() != null && !cat.getIconKey().isBlank())
                    ? cat.getIconKey()
                    : (parent != null ? parent.getIconKey() : null);

            all.add(new CatalogListingView(
                    svc.getId(),
                    svc.getCategorySlug(),
                    cat != null ? cat.getName() : readable(svc.getCategorySlug()),
                    parent != null ? parent.getSlug() : svc.getCategorySlug(),
                    parent != null ? parent.getName() : readable(svc.getCategorySlug()),
                    imageUrl,
                    iconKey,
                    svc.getName(),
                    svc.getSlug(),
                    svc.getDescription(),
                    svc.getPricingMethod(),
                    effectivePrice,
                    svc.getEstimatedMinutes(),
                    svc.getIncludedTasks(),
                    svc.getExcludedTasks(),
                    svc.getRequirements(),
                    warranty != null,
                    warranty == null ? null : warranty.getDurationDays(),
                    warranty == null ? null : warranty.getTerms(),
                    avgRating,
                    svcReviews == null ? 0L : svcReviews.getReviewCount(),
                    bookingCounts.getOrDefault(svc.getId(), 0L),
                    coverageStatus,
                    availableProvidersCount,
                    bookable
            ));
        }

        CatalogSort effectiveSort = sort == null ? CatalogSort.POPULARITY : sort;
        all.sort(comparatorFor(effectiveSort));

        int total = all.size();
        int from = Math.min((int) pageable.getOffset(), total);
        int to = Math.min(from + pageable.getPageSize(), total);
        return new PageImpl<>(all.subList(from, to), pageable, total);
    }

    private Comparator<CatalogListingView> comparatorFor(CatalogSort sort) {
        return switch (sort) {
            case POPULARITY -> Comparator.comparingLong(CatalogListingView::bookingCount).reversed()
                    .thenComparing((CatalogListingView v) -> v.averageRating() == null ? 0.0 : v.averageRating(), Comparator.reverseOrder())
                    .thenComparing(CatalogListingView::name, String.CASE_INSENSITIVE_ORDER);
            case PRICE_ASC -> Comparator.comparing(CatalogListingView::startingPrice, Comparator.nullsLast(BigDecimal::compareTo))
                    .thenComparing(CatalogListingView::name, String.CASE_INSENSITIVE_ORDER);
            case PRICE_DESC -> Comparator.comparing(CatalogListingView::startingPrice, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(CatalogListingView::name, String.CASE_INSENSITIVE_ORDER);
            case RATING -> Comparator.comparing((CatalogListingView v) -> v.averageRating() == null ? -1.0 : v.averageRating(), Comparator.reverseOrder())
                    .thenComparing(CatalogListingView::reviewCount, Comparator.reverseOrder())
                    .thenComparing(CatalogListingView::name, String.CASE_INSENSITIVE_ORDER);
            case AVAILABILITY -> Comparator.comparing(CatalogListingView::bookable, Comparator.reverseOrder())
                    .thenComparing(CatalogListingView::availableProviders, Comparator.reverseOrder())
                    .thenComparing(CatalogListingView::name, String.CASE_INSENSITIVE_ORDER);
            case NAME -> Comparator.comparing(CatalogListingView::name, String.CASE_INSENSITIVE_ORDER);
        };
    }

    private ServiceCoverageStatus resolveCoverage(LocationNode node,
                                                  Map<UUID, LocationNode> byId,
                                                  Map<UUID, ServiceAreaCoverage> coverages) {
        LocationNode cursor = node;
        while (cursor != null) {
            ServiceAreaCoverage rule = coverages.get(cursor.getId());
            if (rule != null) return rule.getStatus();
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return ServiceCoverageStatus.NOT_AVAILABLE;
    }

    private Set<UUID> collectSubtree(UUID rootId, List<LocationNode> activeLocs) {
        Map<UUID, List<UUID>> children = new HashMap<>();
        for (LocationNode n : activeLocs) {
            if (n.getParentId() != null) {
                children.computeIfAbsent(n.getParentId(), ignored -> new ArrayList<>()).add(n.getId());
            }
        }
        Set<UUID> result = new LinkedHashSet<>();
        result.add(rootId);
        Deque<UUID> queue = new ArrayDeque<>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID cur = queue.poll();
            for (UUID child : children.getOrDefault(cur, List.of())) {
                if (result.add(child)) queue.add(child);
            }
        }
        return result;
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String readable(String slug) {
        String spaced = slug.replace('-', ' ').replace('_', ' ');
        String[] parts = spaced.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return out.toString();
    }
}
