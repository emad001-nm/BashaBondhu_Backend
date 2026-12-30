package com.bashabondhu.catalog.application;

import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.api.ServiceDetailsView;
import com.bashabondhu.catalog.api.ServiceDetailsView.AvailableLocationView;
import com.bashabondhu.catalog.api.ServiceDetailsView.ServiceFaqView;
import com.bashabondhu.catalog.api.ServiceDetailsView.ServiceReviewView;
import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.api.PublicProviderView;
import com.bashabondhu.provider.application.PublicProviderService;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.warranty.persistence.WarrantyPolicyRepository;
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
public class ServiceDetailsService {
    private static final Set<BookingStatus> EXCLUDED_STATUSES = Set.of(
            BookingStatus.CANCELLED, BookingStatus.REJECTED, BookingStatus.EXPIRED);

    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final ServicePricingVersionRepository pricingVersions;
    private final WarrantyPolicyRepository warrantyPolicies;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository areaAvailability;
    private final BookingRepository bookings;
    private final CustomerReviewRepository reviews;
    private final UserAccountRepository users;
    private final PublicProviderService publicProviders;
    private final Executor executor;

    public ServiceDetailsService(ServiceOfferingRepository services,
                                 ServiceCategoryRepository categories,
                                 ServicePricingVersionRepository pricingVersions,
                                 WarrantyPolicyRepository warrantyPolicies,
                                 LocationRepository locations,
                                 ServiceAreaCoverageRepository coverages,
                                 ProviderAreaAvailabilityRepository areaAvailability,
                                 BookingRepository bookings,
                                 CustomerReviewRepository reviews,
                                 UserAccountRepository users,
                                 PublicProviderService publicProviders,
                                 @Qualifier("applicationTaskExecutor") Executor executor) {
        this.services = services;
        this.categories = categories;
        this.pricingVersions = pricingVersions;
        this.warrantyPolicies = warrantyPolicies;
        this.locations = locations;
        this.coverages = coverages;
        this.areaAvailability = areaAvailability;
        this.bookings = bookings;
        this.reviews = reviews;
        this.users = users;
        this.publicProviders = publicProviders;
        this.executor = executor;
    }

    @Cacheable(cacheNames = "public-service-details", key = "#id + ':' + (#locationId == null ? 'all' : #locationId.toString())")
    public ServiceDetailsView getDetails(UUID id, UUID locationId) {
        ServiceOffering svc = services.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("Service not found."));

        LocalDate today = LocalDate.now();
        // Run independent MongoDB Atlas reads in parallel instead of ~12 sequential RTTs.
        var catsFuture = CompletableFuture.supplyAsync(
                categories::findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc, executor);
        var priceFuture = CompletableFuture.supplyAsync(() -> pricingVersions
                .findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(svc.getId(), today), executor);
        var warrantyFuture = CompletableFuture.supplyAsync(() -> warrantyPolicies
                .findByServiceIdAndActiveTrueAndEffectiveFromLessThanEqual(svc.getId(), today), executor);
        var locationsFuture = CompletableFuture.supplyAsync(() -> locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive).toList(), executor);
        var coveragesFuture = CompletableFuture.supplyAsync(coverages::findAll, executor);
        var bookingCountFuture = CompletableFuture.supplyAsync(
                () -> bookings.countByServiceIdAndStatusNotIn(svc.getId(), EXCLUDED_STATUSES), executor);
        var reviewsFuture = CompletableFuture.supplyAsync(
                () -> reviews.findByServiceIdAndVisibilityOrderByCreatedAtDesc(svc.getId(), ReviewVisibility.PUBLISHED), executor);
        var providersFuture = CompletableFuture.supplyAsync(
                () -> publicProviders.providersForService(svc.getId(), 100), executor);

        List<ServiceCategory> loadedCategories = catsFuture.join();
        Set<UUID> activeRootIds = loadedCategories.stream().filter(c -> c.getParentId() == null)
                .map(ServiceCategory::getId).collect(Collectors.toSet());
        List<ServiceCategory> allCats = loadedCategories.stream()
                .filter(c -> c.getParentId() == null || activeRootIds.contains(c.getParentId())).toList();
        Map<String, ServiceCategory> bySlug = new HashMap<>();
        Map<UUID, ServiceCategory> byId = new HashMap<>();
        for (ServiceCategory c : allCats) {
            bySlug.put(c.getSlug().toLowerCase(Locale.ROOT), c);
            byId.put(c.getId(), c);
        }
        ServiceCategory cat = bySlug.get(svc.getCategorySlug().toLowerCase(Locale.ROOT));
        if (cat == null) throw new NotFoundException("Service category is not active.");
        ServiceCategory parent = (cat != null && cat.getParentId() != null) ? byId.get(cat.getParentId()) : cat;

        BigDecimal effectivePrice = priceFuture.join()
                .map(v -> v.getStartingPrice() == null ? v.getDefaultPrice() : v.getStartingPrice())
                .orElse(svc.getStartingPrice());
        if (svc.getPricingMethod() == PricingMethod.QUOTATION_REQUIRED
                || svc.getPricingMethod() == PricingMethod.INSPECTION_REQUIRED) {
            effectivePrice = null;
        }

        var warranty = warrantyFuture.join().orElse(null);

        // Available active locations
        List<LocationNode> activeLocations = locationsFuture.join();
        Map<UUID, LocationNode> locById = activeLocations.stream()
                .collect(Collectors.toMap(LocationNode::getId, n -> n, (a, b) -> a));
        Map<UUID, ServiceAreaCoverage> covMap = coveragesFuture.join().stream()
                .collect(Collectors.toMap(ServiceAreaCoverage::getLocationId, c -> c, (a, b) -> a));

        List<AvailableLocationView> availableLocViews = activeLocations.stream()
                .filter(node -> resolveCoverage(node, locById, covMap) == ServiceCoverageStatus.ACTIVE)
                .limit(24)
                .map(node -> new AvailableLocationView(node.getId(), node.getName(), node.getLevel().name(), "ACTIVE"))
                .toList();

        String coverageStatus = "UNSPECIFIED";
        boolean bookable = false;
        Set<UUID> matchingLocationIds = Set.of();
        CompletableFuture<Set<UUID>> providersHereFuture = null;
        if (locationId != null) {
            LocationNode target = locById.get(locationId);
            ServiceCoverageStatus resolved = target == null ? ServiceCoverageStatus.NOT_AVAILABLE : resolveCoverage(target, locById, covMap);
            coverageStatus = resolved.name();
            if (target != null) {
                matchingLocationIds = collectSubtree(target.getId(), activeLocations);
                final Set<UUID> subtree = matchingLocationIds;
                // Overlap location-availability lookup with reviews, booking count, and provider hydration.
                providersHereFuture = CompletableFuture.supplyAsync(() -> areaAvailability
                        .findByLocationIdInAndAvailableTrue(subtree).stream()
                        .map(ProviderAreaAvailability::getProviderId)
                        .collect(Collectors.toSet()), executor);
            }
        }

        long bookingCount = bookingCountFuture.join();

        List<CustomerReview> publishedReviews = reviewsFuture.join();
        Double averageRating = publishedReviews.isEmpty() ? null :
                Math.round(publishedReviews.stream().mapToInt(CustomerReview::getRating).average().orElse(0.0) * 10.0) / 10.0;

        Set<UUID> customerIds = publishedReviews.stream().map(CustomerReview::getCustomerId).collect(Collectors.toSet());
        Map<UUID, String> names = customerIds.isEmpty() ? Map.of() :
                users.findAllById(customerIds).stream()
                        .collect(Collectors.toMap(UserAccount::getId, u -> PublicProviderService.shortName(u.getFullName()), (a, b) -> a));

        List<ServiceReviewView> reviewViews = publishedReviews.stream().limit(12)
                .map(r -> new ServiceReviewView(r.getId(), names.getOrDefault(r.getCustomerId(), "Verified customer"),
                        r.getRating(), r.getBody(), r.getCreatedAt()))
                .toList();

        List<PublicProviderView> availableProViews = providersFuture.join();
        if (locationId != null) {
            Set<UUID> providersAvailableHere = providersHereFuture == null ? Set.of() : providersHereFuture.join();
            availableProViews = availableProViews.stream()
                    .filter(provider -> providersAvailableHere.contains(provider.id()))
                    .limit(6)
                    .toList();
            bookable = coverageStatus.equals(ServiceCoverageStatus.ACTIVE.name()) && !availableProViews.isEmpty();
        }

        String imageUrl = (cat != null && cat.getImageUrl() != null && !cat.getImageUrl().isBlank())
                ? cat.getImageUrl()
                : (parent != null && parent.getImageUrl() != null && !parent.getImageUrl().isBlank()
                        ? parent.getImageUrl() : null);
        String iconKey = (cat != null && cat.getIconKey() != null && !cat.getIconKey().isBlank())
                ? cat.getIconKey()
                : (parent != null ? parent.getIconKey() : null);

        List<ServiceFaqView> faqs = buildFaqs(svc.getPricingMethod(), warranty != null, warranty == null ? null : warranty.getDurationDays());

        return new ServiceDetailsView(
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
                averageRating,
                publishedReviews.size(),
                bookingCount,
                coverageStatus,
                bookable,
                availableLocViews,
                availableProViews,
                reviewViews,
                faqs
        );
    }

    private List<ServiceFaqView> buildFaqs(PricingMethod method, boolean hasWarranty, Integer warrantyDays) {
        String priceAnswer = switch (method) {
            case FIXED_PRICE -> "This service uses a fixed base rate shown above. Any extra spare parts or out-of-scope repairs require your approval first.";
            case STARTING_FROM -> "The listed amount is the starting price. Final charges depend on job size or parts needed, confirmed before work starts.";
            case QUOTATION_REQUIRED -> "After you submit your request with problem details, verified providers send itemized quotations for you to compare and approve.";
            case INSPECTION_REQUIRED -> "A technician inspects the issue on-site first and shares a clear quote before performing any repair work.";
        };
        String warrantyAnswer = hasWarranty
                ? "Yes. This service includes a " + (warrantyDays != null ? warrantyDays + "-day" : "written") + " warranty. Terms are displayed above and claims can be filed from completed bookings."
                : "No standalone warranty policy is currently active for this service. Check the scope details before confirming.";
        return List.of(
                new ServiceFaqView("How does pricing work for this service?", priceAnswer),
                new ServiceFaqView("Is warranty included?", warrantyAnswer),
                new ServiceFaqView("Who performs the service?", "Only approved, identity-verified providers active in your selected location can accept or quote on your request."),
                new ServiceFaqView("Can I cancel after booking?", "Pending and confirmed bookings can be cancelled with a reason from your customer dashboard.")
        );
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

    private Set<UUID> collectSubtree(UUID rootId, List<LocationNode> activeLocations) {
        Map<UUID, List<UUID>> children = new HashMap<>();
        for (LocationNode node : activeLocations) {
            if (node.getParentId() != null) {
                children.computeIfAbsent(node.getParentId(), ignored -> new ArrayList<>()).add(node.getId());
            }
        }
        Set<UUID> result = new HashSet<>();
        Deque<UUID> queue = new ArrayDeque<>();
        result.add(rootId);
        queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID current = queue.removeFirst();
            for (UUID child : children.getOrDefault(current, List.of())) {
                if (result.add(child)) queue.addLast(child);
            }
        }
        return result;
    }

    private static String readable(String slug) {
        String[] parts = slug.replace('-', ' ').replace('_', ' ').split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return out.toString();
    }
}
