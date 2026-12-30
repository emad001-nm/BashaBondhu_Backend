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
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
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
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Service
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
    private final ProviderServiceCapabilityRepository capabilities;
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final CustomerReviewRepository reviews;
    private final Executor executor;

    public CatalogListingService(ServiceOfferingRepository services,
                                 ServiceCategoryRepository categories,
                                 ServicePricingVersionRepository pricingVersions,
                                 WarrantyPolicyRepository warrantyPolicies,
                                 LocationRepository locations,
                                 ServiceAreaCoverageRepository coverages,
                                 ProviderAreaAvailabilityRepository areaAvailability,
                                 ProviderServiceCapabilityRepository capabilities,
                                 UserAccountRepository users,
                                 BookingRepository bookings,
                                 CustomerReviewRepository reviews,
                                 @Qualifier("applicationTaskExecutor") Executor executor) {
        this.services = services;
        this.categories = categories;
        this.pricingVersions = pricingVersions;
        this.warrantyPolicies = warrantyPolicies;
        this.locations = locations;
        this.coverages = coverages;
        this.areaAvailability = areaAvailability;
        this.capabilities = capabilities;
        this.users = users;
        this.bookings = bookings;
        this.reviews = reviews;
        this.executor = executor;
    }

    @Cacheable(cacheNames = "public-service-catalog")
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
        if ((query == null || query.isBlank()) && categorySlug == null && subcategorySlug == null
                && !availableOnly && minPrice == null && maxPrice == null
                && minRating == null && (sort == null || sort == CatalogSort.POPULARITY)) {
            return defaultPopularPage(pageable, locationId);
        }

        LocalDate today = LocalDate.now();
        // Run independent catalog, category, location, coverage, booking, and review reads in parallel.
        var catsFuture = CompletableFuture.supplyAsync(
                categories::findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc, executor);
        var servicesFuture = CompletableFuture.supplyAsync(
                () -> services.findByActiveTrue(Pageable.unpaged()).getContent(), executor);
        var bookingCountsFuture = CompletableFuture.supplyAsync(
                () -> bookings.countServiceBookings(EXCLUDED_POPULARITY_STATUSES), executor);
        var reviewSummaryFuture = CompletableFuture.supplyAsync(
                () -> reviews.summarizeByService(ReviewVisibility.PUBLISHED), executor);
        var activeLocsFuture = locationId == null ? null : CompletableFuture.supplyAsync(
                () -> locations.findAllByOrderByLevelAscNameAsc().stream().filter(LocationNode::isActive).toList(), executor);
        var covsFuture = locationId == null ? null : CompletableFuture.supplyAsync(coverages::findAll, executor);
        var activeProviderIdsFuture = locationId == null ? null : CompletableFuture.supplyAsync(
                () -> users.findIdsByRoleAndStatus(Role.PROVIDER, AccountStatus.ACTIVE), executor);
        var globalProviderCountFuture = locationId != null ? null : CompletableFuture.supplyAsync(
                () -> users.countByRoleAndStatus(Role.PROVIDER, AccountStatus.ACTIVE), executor);

        List<ServiceCategory> loadedCategories = catsFuture.join();
        Set<UUID> activeRootIds = loadedCategories.stream().filter(c -> c.getParentId() == null)
                .map(ServiceCategory::getId).collect(Collectors.toSet());
        List<ServiceCategory> activeCategories = loadedCategories.stream()
                .filter(c -> c.getParentId() == null || activeRootIds.contains(c.getParentId())).toList();
        Map<String, ServiceCategory> catBySlug = new HashMap<>();
        Map<UUID, ServiceCategory> catById = new HashMap<>();
        for (ServiceCategory c : activeCategories) {
            catBySlug.put(c.getSlug().toLowerCase(Locale.ROOT), c);
            catById.put(c.getId(), c);
        }

        // Resolve location coverage and available providers (reuse fetched provider IDs — no duplicate DB call!)
        String coverageStatus = "UNSPECIFIED";
        long availableProvidersCount;
        boolean locationActiveAndCovered = false;
        Set<UUID> availableProviderIds = Set.of();
        if (locationId != null) {
            List<LocationNode> activeLocs = activeLocsFuture.join();
            Map<UUID, LocationNode> locById = activeLocs.stream()
                    .collect(Collectors.toMap(LocationNode::getId, n -> n, (a, b) -> a));
            Map<UUID, ServiceAreaCoverage> covMap = covsFuture.join().stream()
                    .collect(Collectors.toMap(ServiceAreaCoverage::getLocationId, c -> c, (a, b) -> a));
            LocationNode selected = locById.get(locationId);
            if (selected == null) {
                coverageStatus = ServiceCoverageStatus.NOT_AVAILABLE.name();
                availableProvidersCount = 0;
            } else {
                ServiceCoverageStatus resolved = resolveCoverage(selected, locById, covMap);
                coverageStatus = resolved.name();
                locationActiveAndCovered = resolved == ServiceCoverageStatus.ACTIVE;
                Set<UUID> matchingLocationIds = collectSubtree(selected.getId(), activeLocs);
                Set<UUID> activeIds = activeProviderIdsFuture.join();
                availableProviderIds = areaAvailability.findByLocationIdInAndAvailableTrue(matchingLocationIds).stream()
                        .map(ProviderAreaAvailability::getProviderId)
                        .filter(activeIds::contains)
                        .collect(Collectors.toSet());
                availableProvidersCount = availableProviderIds.size();
            }
        } else {
            availableProvidersCount = globalProviderCountFuture.join();
        }

        List<ServiceOffering> activeServices = servicesFuture.join();
        List<UUID> activeServiceIds = activeServices.stream().map(ServiceOffering::getId).toList();
        final Set<UUID> preloadedAvailableProviders = availableProviderIds;
        var providersByServiceFuture = (locationId == null || !locationActiveAndCovered || preloadedAvailableProviders.isEmpty() || activeServiceIds.isEmpty())
                ? CompletableFuture.completedFuture(Map.<UUID, Long>of())
                : CompletableFuture.supplyAsync(
                        () -> countAvailableProvidersByService(activeServiceIds, preloadedAvailableProviders), executor);

        var pricesFuture = CompletableFuture.supplyAsync(
                () -> activeServiceIds.isEmpty() ? List.<com.bashabondhu.catalog.domain.ServicePricingVersion>of()
                        : pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(activeServiceIds), executor);
        var warrantiesFuture = CompletableFuture.supplyAsync(
                () -> activeServiceIds.isEmpty() ? List.<com.bashabondhu.warranty.domain.WarrantyPolicy>of()
                        : warrantyPolicies.findAllByServiceIdInAndActiveTrueAndEffectiveFromLessThanEqual(activeServiceIds, today), executor);
        Map<UUID, Long> availableProvidersByService = providersByServiceFuture.join();

        // Read popularity, review summaries, current prices and warranties in batches.
        Map<UUID, Long> bookingCounts = new HashMap<>();
        bookingCountsFuture.join()
                .forEach(row -> bookingCounts.put(row.getServiceId(), row.getBookingCount()));
        Map<UUID, CustomerReviewRepository.ServiceReviewSummary> reviewsByService = new HashMap<>();
        reviewSummaryFuture.join()
                .forEach(row -> reviewsByService.put(row.getServiceId(), row));
        Map<UUID, BigDecimal> currentPrices = new HashMap<>();
        for (var version : pricesFuture.join()) {
            if (!version.getEffectiveFrom().isAfter(today)) {
                currentPrices.putIfAbsent(version.getServiceId(),
                        version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice());
            }
        }
        Map<UUID, com.bashabondhu.warranty.domain.WarrantyPolicy> warrantyByService = new HashMap<>();
        for (var policy : warrantiesFuture.join()) {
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
        List<CatalogListingView> all = new ArrayList<>();
        for (ServiceOffering svc : activeServices) {
            String svcSlug = svc.getCategorySlug().toLowerCase(Locale.ROOT);
            if (allowedSlugs != null && !allowedSlugs.contains(svcSlug)) continue;

            ServiceCategory cat = catBySlug.get(svcSlug);
            if (cat == null) continue;
            ServiceCategory parent = (cat != null && cat.getParentId() != null) ? catById.get(cat.getParentId()) : cat;

            if (term != null) {
                String haystack = (svc.getName() + " " + svc.getDescription() + " " + svcSlug + " " +
                        (cat != null ? cat.getName() : "") + " " +
                        (parent != null ? parent.getName() : "")).toLowerCase(Locale.ROOT);
                if (!haystack.contains(term)) continue;
            }

            long serviceProviderCount = availableProvidersByService.getOrDefault(svc.getId(), 0L);
            boolean serviceBookable = locationActiveAndCovered && serviceProviderCount > 0;
            if (availableOnly && locationId != null && !serviceBookable) continue;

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
                    : (parent != null && parent.getImageUrl() != null && !parent.getImageUrl().isBlank()
                            ? parent.getImageUrl() : null);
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
                    // Task collections belong to the detail response. Reading
                    // these lazy collections here caused three queries per card.
                    List.of(),
                    List.of(),
                    List.of(),
                    warranty != null,
                    warranty == null ? null : warranty.getDurationDays(),
                    warranty == null ? null : warranty.getTerms(),
                    avgRating,
                    svcReviews == null ? 0L : svcReviews.getReviewCount(),
                    bookingCounts.getOrDefault(svc.getId(), 0L),
                    coverageStatus,
                    locationId == null ? availableProvidersCount : serviceProviderCount,
                    serviceBookable
            ));
        }

        CatalogSort effectiveSort = sort == null ? CatalogSort.POPULARITY : sort;
        all.sort(comparatorFor(effectiveSort));

        int total = all.size();
        int from = Math.min((int) pageable.getOffset(), total);
        int to = Math.min(from + pageable.getPageSize(), total);
        return new PageImpl<>(all.subList(from, to), pageable, total);
    }

    /** Fast path for Homepage & All Services: run independent MongoDB reads in parallel and hydrate only one page. */
    private Page<CatalogListingView> defaultPopularPage(Pageable pageable, UUID locationId) {
        int limit = pageable.getPageSize();
        long offset = pageable.getOffset();
        LocalDate today = LocalDate.now();

        // Wave 1: run categories + optional location/coverage/provider reads concurrently.
        var categoriesFuture = CompletableFuture.supplyAsync(
                categories::findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc, executor);
        var activeLocsFuture = locationId == null ? null : CompletableFuture.supplyAsync(
                () -> locations.findAllByOrderByLevelAscNameAsc().stream().filter(LocationNode::isActive).toList(), executor);
        var covsFuture = locationId == null ? null : CompletableFuture.supplyAsync(coverages::findAll, executor);
        var activeProviderIdsFuture = locationId == null ? null : CompletableFuture.supplyAsync(
                () -> users.findIdsByRoleAndStatus(Role.PROVIDER, AccountStatus.ACTIVE), executor);
        var globalProviderCountFuture = locationId != null ? null : CompletableFuture.supplyAsync(
                () -> users.countByRoleAndStatus(Role.PROVIDER, AccountStatus.ACTIVE), executor);

        List<ServiceCategory> loadedCategories = categoriesFuture.join();
        Set<UUID> activeRootIds = loadedCategories.stream().filter(c -> c.getParentId() == null)
                .map(ServiceCategory::getId).collect(Collectors.toSet());
        List<ServiceCategory> activeCategories = loadedCategories.stream()
                .filter(c -> c.getParentId() == null || activeRootIds.contains(c.getParentId())).toList();
        Set<String> activeCategorySlugs = activeCategories.stream().map(c -> c.getSlug().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        // Wave 2: rank + total count in parallel.
        var rankedFuture = CompletableFuture.supplyAsync(
                () -> services.findPopularActivePage(limit, offset, activeCategorySlugs), executor);
        var totalFuture = CompletableFuture.supplyAsync(
                () -> services.countActiveByCategorySlugs(activeCategorySlugs), executor);
        List<ServiceOfferingRepository.PopularCatalogRow> ranked = rankedFuture.join();
        long total = totalFuture.join();
        if (ranked.isEmpty()) return new PageImpl<>(List.of(), pageable, total);

        // Wave 3: hydrate page services, prices, warranties in parallel (one round-trip instead of 3).
        List<UUID> ids = ranked.stream().map(ServiceOfferingRepository.PopularCatalogRow::getId).toList();
        var servicesFuture = CompletableFuture.supplyAsync(() -> {
            Map<UUID, ServiceOffering> map = new HashMap<>();
            services.findAllById(ids).forEach(service -> map.put(service.getId(), service));
            return map;
        }, executor);
        var pricesFuture = CompletableFuture.supplyAsync(
                () -> pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(ids), executor);
        var warrantiesFuture = CompletableFuture.supplyAsync(
                () -> warrantyPolicies.findAllByServiceIdInAndActiveTrueAndEffectiveFromLessThanEqual(ids, today), executor);

        String coverageStatus = "UNSPECIFIED";
        long availableProviders;
        Set<UUID> availableProviderIds = Set.of();
        boolean locationActiveAndCovered = false;
        if (locationId == null) {
            availableProviders = globalProviderCountFuture.join();
        } else {
            List<LocationNode> activeLocations = activeLocsFuture.join();
            Map<UUID, LocationNode> locationsById = activeLocations.stream()
                    .collect(Collectors.toMap(LocationNode::getId, node -> node, (first, ignored) -> first));
            Map<UUID, ServiceAreaCoverage> coverageByLocation = covsFuture.join().stream()
                    .collect(Collectors.toMap(ServiceAreaCoverage::getLocationId, coverage -> coverage, (first, ignored) -> first));
            LocationNode selected = locationsById.get(locationId);
            if (selected == null) {
                coverageStatus = ServiceCoverageStatus.NOT_AVAILABLE.name();
                availableProviders = 0;
            } else {
                ServiceCoverageStatus resolved = resolveCoverage(selected, locationsById, coverageByLocation);
                coverageStatus = resolved.name();
                locationActiveAndCovered = resolved == ServiceCoverageStatus.ACTIVE;
                Set<UUID> matchingLocationIds = collectSubtree(selected.getId(), activeLocations);
                Set<UUID> activeIds = activeProviderIdsFuture.join();
                availableProviderIds = areaAvailability.findByLocationIdInAndAvailableTrue(matchingLocationIds).stream()
                        .map(ProviderAreaAvailability::getProviderId)
                        .filter(activeIds::contains)
                        .collect(Collectors.toSet());
                availableProviders = availableProviderIds.size();
            }
        }

        final Set<UUID> preloadedAvailableProviders = availableProviderIds;
        var providersByServiceFuture = (locationId == null || !locationActiveAndCovered || preloadedAvailableProviders.isEmpty())
                ? CompletableFuture.completedFuture(Map.<UUID, Long>of())
                : CompletableFuture.supplyAsync(
                        () -> countAvailableProvidersByService(ids, preloadedAvailableProviders), executor);

        Map<UUID, ServiceOffering> servicesById = servicesFuture.join();
        Map<String, ServiceCategory> categoriesBySlug = new HashMap<>();
        Map<UUID, ServiceCategory> categoriesById = new HashMap<>();
        activeCategories.forEach(category -> {
            categoriesBySlug.put(category.getSlug().toLowerCase(Locale.ROOT), category);
            categoriesById.put(category.getId(), category);
        });

        Map<UUID, BigDecimal> currentPrices = new HashMap<>();
        for (var version : pricesFuture.join()) {
            if (!version.getEffectiveFrom().isAfter(today)) {
                currentPrices.putIfAbsent(version.getServiceId(),
                        version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice());
            }
        }
        Map<UUID, com.bashabondhu.warranty.domain.WarrantyPolicy> warranties = new HashMap<>();
        for (var policy : warrantiesFuture.join()) {
            warranties.put(policy.getServiceId(), policy);
        }
        Map<UUID, Long> availableProvidersByService = providersByServiceFuture.join();

        List<CatalogListingView> content = new ArrayList<>(ranked.size());
        for (var row : ranked) {
            ServiceOffering service = servicesById.get(row.getId());
            if (service == null) continue;
            String serviceCategorySlug = service.getCategorySlug().toLowerCase(Locale.ROOT);
            ServiceCategory category = categoriesBySlug.get(serviceCategorySlug);
            ServiceCategory parent = category != null && category.getParentId() != null
                    ? categoriesById.get(category.getParentId()) : category;
            BigDecimal price = currentPrices.getOrDefault(service.getId(), service.getStartingPrice());
            if (service.getPricingMethod() == PricingMethod.QUOTATION_REQUIRED
                    || service.getPricingMethod() == PricingMethod.INSPECTION_REQUIRED) price = null;
            var warranty = warranties.get(service.getId());
            String image = (category != null && category.getImageUrl() != null && !category.getImageUrl().isBlank())
                    ? category.getImageUrl()
                    : (parent != null && parent.getImageUrl() != null && !parent.getImageUrl().isBlank()
                            ? parent.getImageUrl() : null);
            String icon = category != null && category.getIconKey() != null && !category.getIconKey().isBlank()
                    ? category.getIconKey() : parent == null ? null : parent.getIconKey();
            Double rating = row.getAverageRating() == null ? null : Math.round(row.getAverageRating() * 10.0) / 10.0;
            long serviceProviderCount = availableProvidersByService.getOrDefault(service.getId(), 0L);
            boolean serviceBookable = locationActiveAndCovered && serviceProviderCount > 0;
            content.add(new CatalogListingView(service.getId(), service.getCategorySlug(),
                    category == null ? readable(service.getCategorySlug()) : category.getName(),
                    parent == null ? service.getCategorySlug() : parent.getSlug(),
                    parent == null ? readable(service.getCategorySlug()) : parent.getName(), image, icon,
                    service.getName(), service.getSlug(), service.getDescription(), service.getPricingMethod(), price,
                    service.getEstimatedMinutes(), List.of(), List.of(), List.of(), warranty != null,
                    warranty == null ? null : warranty.getDurationDays(), warranty == null ? null : warranty.getTerms(),
                    rating, row.getReviewCount() == null ? 0 : row.getReviewCount(),
                    row.getBookingCount() == null ? 0 : row.getBookingCount(), coverageStatus,
                    locationId == null ? availableProviders : serviceProviderCount, serviceBookable));
        }
        return new PageImpl<>(content, pageable, total);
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

    private Map<UUID, Long> countAvailableProvidersByService(Collection<UUID> serviceIds,
                                                              Set<UUID> availableProviderIds) {
        if (serviceIds.isEmpty() || availableProviderIds.isEmpty()) return Map.of();

        Map<UUID, Set<UUID>> providersByService = new HashMap<>();
        capabilities.findByServiceIdInAndStatusAndEnabledTrue(serviceIds, ProviderCapabilityStatus.APPROVED)
                .stream()
                .filter(capability -> availableProviderIds.contains(capability.getProviderId()))
                .forEach(capability -> providersByService
                        .computeIfAbsent(capability.getServiceId(), ignored -> new HashSet<>())
                        .add(capability.getProviderId()));
        Map<UUID, Long> counts = new HashMap<>();
        providersByService.forEach((serviceId, providers) -> counts.put(serviceId, (long) providers.size()));
        return counts;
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
