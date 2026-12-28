package com.bashabondhu.publicapi;

import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.notification.domain.AnnouncementStatus;
import com.bashabondhu.notification.persistence.PlatformAnnouncementRepository;
import com.bashabondhu.promotion.domain.DiscountType;
import com.bashabondhu.promotion.domain.Promotion;
import com.bashabondhu.promotion.persistence.PromotionRepository;
import com.bashabondhu.provider.application.PublicProviderService;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import com.bashabondhu.settings.domain.PlatformSettings;
import com.bashabondhu.settings.persistence.PlatformSettingsRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Service
public class PublicHomepageService {
    private final PlatformSettingsRepository settings;
    private final CustomerReviewRepository reviews;
    private final PromotionRepository promotions;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository areaAvailability;
    private final UserAccountRepository users;
    private final ServiceOfferingRepository services;
    private final PlatformAnnouncementRepository announcements;
    private final Executor executor;

    public PublicHomepageService(PlatformSettingsRepository settings,
                                 CustomerReviewRepository reviews,
                                 PromotionRepository promotions,
                                 LocationRepository locations,
                                 ServiceAreaCoverageRepository coverages,
                                 ProviderAreaAvailabilityRepository areaAvailability,
                                 UserAccountRepository users,
                                 ServiceOfferingRepository services,
                                 PlatformAnnouncementRepository announcements,
                                 @Qualifier("applicationTaskExecutor") Executor executor) {
        this.settings = settings;
        this.reviews = reviews;
        this.promotions = promotions;
        this.locations = locations;
        this.coverages = coverages;
        this.areaAvailability = areaAvailability;
        this.users = users;
        this.services = services;
        this.announcements = announcements;
        this.executor = executor;
    }

    public HomepageMetaView homepageMeta() {
        LocalDate today = LocalDate.now();
        // Run all independent MongoDB Atlas reads in parallel (~1-2 RTTs instead of 8).
        var settingsFuture = CompletableFuture.supplyAsync(
                () -> settings.findById("platform").orElseGet(PlatformSettings::defaults), executor);
        var reviewsFuture = CompletableFuture.supplyAsync(() -> reviews
                .findTop12ByVisibilityAndRatingGreaterThanEqualOrderByCreatedAtDesc(ReviewVisibility.PUBLISHED, 4), executor);
        var promosFuture = CompletableFuture.supplyAsync(() -> promotions
                .findByActiveTrueAndStartsOnLessThanEqualAndExpiresOnGreaterThanEqualOrderByExpiresOnAsc(today, today), executor);
        var coverageFuture = CompletableFuture.supplyAsync(this::buildCoverageDivisions, executor);
        var announcementsFuture = CompletableFuture.supplyAsync(
                () -> announcements.findTop10ByStatusOrderByCreatedAtDesc(AnnouncementStatus.PUBLISHED), executor);

        PlatformSettings current = settingsFuture.join();
        SiteInfoView siteInfo = new SiteInfoView(
                current.getPlatformName(),
                current.getHomepageHeroImageUrl(),
                current.getContactEmail(),
                current.getSupportPhone(),
                current.getDefaultLanguage(),
                current.getDefaultCurrency(),
                current.getCancellationPolicy(),
                current.getPrivacyPolicy(),
                current.getTermsAndConditions()
        );

        List<CustomerReview> rawTestimonials = reviewsFuture.join();
        Set<UUID> testimonialServiceIds = rawTestimonials.stream().map(CustomerReview::getServiceId).collect(Collectors.toSet());
        Set<UUID> customerIds = rawTestimonials.stream().map(CustomerReview::getCustomerId).collect(Collectors.toSet());
        var serviceNamesFuture = CompletableFuture.supplyAsync(() -> testimonialServiceIds.isEmpty() ? Map.<UUID, String>of() :
                services.findAllById(testimonialServiceIds).stream()
                        .collect(Collectors.toMap(ServiceOffering::getId, ServiceOffering::getName, (a, b) -> a)), executor);
        var customerNamesFuture = CompletableFuture.supplyAsync(() -> customerIds.isEmpty() ? Map.<UUID, String>of() :
                users.findAllById(customerIds).stream()
                        .collect(Collectors.toMap(UserAccount::getId, u -> PublicProviderService.shortName(u.getFullName()), (a, b) -> a)), executor);
        Map<UUID, String> serviceNames = serviceNamesFuture.join();
        Map<UUID, String> customerShortNames = customerNamesFuture.join();
        List<TestimonialView> testimonials = rawTestimonials.stream()
                .limit(6)
                .map(r -> new TestimonialView(
                        r.getId(),
                        customerShortNames.getOrDefault(r.getCustomerId(), "Verified customer"),
                        serviceNames.getOrDefault(r.getServiceId(), "Home service"),
                        r.getRating(),
                        r.getBody(),
                        r.getCreatedAt()))
                .toList();

        List<Promotion> activePromos = promosFuture.join().stream()
                .filter(p -> p.getUsageLimit() == null || p.getUsageCount() < p.getUsageLimit())
                .limit(6)
                .toList();
        List<PublicPromotionView> promoViews = activePromos.stream()
                .map(p -> new PublicPromotionView(
                        p.getId(),
                        p.getCode(),
                        p.getName(),
                        p.getDescription(),
                        p.getDiscountType(),
                        p.getDiscountAmount(),
                        p.getMinimumBookingValue(),
                        p.getMaximumDiscount(),
                        p.getExpiresOn(),
                        p.getEligibleServiceIds().size(),
                        p.getEligibleLocationIds().size()))
                .toList();

        List<CoverageDivisionView> coverageDivisions = coverageFuture.join();

        Instant now = Instant.now();
        List<PublicAnnouncementView> publishedNotices = announcementsFuture.join().stream()
                .filter(a -> a.getExpiresAt() == null || a.getExpiresAt().isAfter(now))
                .filter(a -> a.getPublishAt() == null || !a.getPublishAt().isAfter(now))
                .limit(6)
                .map(a -> new PublicAnnouncementView(a.getId(), a.getTitle(), a.getBody(), a.getPublishAt() != null ? a.getPublishAt() : a.getCreatedAt()))
                .toList();

        return new HomepageMetaView(siteInfo, testimonials, promoViews, coverageDivisions, publishedNotices);
    }

    private List<CoverageDivisionView> buildCoverageDivisions() {
        var locsFuture = CompletableFuture.supplyAsync(() -> locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive).toList(), executor);
        var covsFuture = CompletableFuture.supplyAsync(coverages::findAll, executor);
        var availFuture = CompletableFuture.supplyAsync(areaAvailability::findByAvailableTrue, executor);

        List<LocationNode> allActive = locsFuture.join();
        Map<UUID, LocationNode> byId = allActive.stream()
                .collect(Collectors.toMap(LocationNode::getId, n -> n, (a, b) -> a));
        Map<UUID, ServiceAreaCoverage> coverageByLocation = covsFuture.join().stream()
                .collect(Collectors.toMap(ServiceAreaCoverage::getLocationId, c -> c, (a, b) -> a));
        Map<UUID, List<LocationNode>> childrenByParent = allActive.stream()
                .filter(n -> n.getParentId() != null)
                .collect(Collectors.groupingBy(LocationNode::getParentId));
        List<LocationNode> districts = allActive.stream()
                .filter(n -> n.getLevel() == LocationLevel.DISTRICT)
                .toList();
        Map<UUID, Set<UUID>> availableProvidersByLocation = new HashMap<>();
        for (ProviderAreaAvailability avail : availFuture.join()) {
            availableProvidersByLocation.computeIfAbsent(avail.getLocationId(), ignored -> new HashSet<>()).add(avail.getProviderId());
        }

        return allActive.stream()
                .filter(n -> n.getLevel() == LocationLevel.DIVISION)
                .map(div -> {
                    ServiceCoverageStatus status = resolveStatus(div, byId, coverageByLocation);
                    Set<UUID> subtree = collectSubtree(div.getId(), childrenByParent);
                    long activeDistricts = 0;
                    long totalDistricts = 0;
                    for (LocationNode dist : districts) {
                        if (!subtree.contains(dist.getId())) continue;
                        totalDistricts++;
                        if (resolveStatus(dist, byId, coverageByLocation) == ServiceCoverageStatus.ACTIVE) {
                            activeDistricts++;
                        }
                    }
                    Set<UUID> providersInDivision = new HashSet<>();
                    for (UUID locId : subtree) {
                        providersInDivision.addAll(availableProvidersByLocation.getOrDefault(locId, Set.of()));
                    }
                    return new CoverageDivisionView(div.getId(), div.getName(), div.getCode(), status, activeDistricts, totalDistricts, providersInDivision.size());
                })
                .toList();
    }

    private Set<UUID> collectSubtree(UUID rootId, Map<UUID, List<LocationNode>> childrenByParent) {
        Set<UUID> ids = new LinkedHashSet<>();
        ids.add(rootId);
        Deque<UUID> queue = new ArrayDeque<>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            for (LocationNode child : childrenByParent.getOrDefault(current, List.of())) {
                if (ids.add(child.getId())) queue.add(child.getId());
            }
        }
        return ids;
    }

    private ServiceCoverageStatus resolveStatus(LocationNode node, Map<UUID, LocationNode> byId, Map<UUID, ServiceAreaCoverage> coverages) {
        LocationNode cursor = node;
        while (cursor != null) {
            ServiceAreaCoverage rule = coverages.get(cursor.getId());
            if (rule != null) return rule.getStatus();
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return ServiceCoverageStatus.NOT_AVAILABLE;
    }

    public record HomepageMetaView(
            SiteInfoView siteInfo,
            List<TestimonialView> testimonials,
            List<PublicPromotionView> activePromotions,
            List<CoverageDivisionView> coverageDivisions,
            List<PublicAnnouncementView> announcements
    ) {}

    public record SiteInfoView(
            String platformName,
            String homepageHeroImageUrl,
            String contactEmail,
            String supportPhone,
            String defaultLanguage,
            String defaultCurrency,
            String cancellationPolicy,
            String privacyPolicy,
            String termsAndConditions
    ) {}

    public record TestimonialView(
            UUID id,
            String customerName,
            String serviceName,
            int rating,
            String body,
            Instant createdAt
    ) {}

    public record PublicPromotionView(
            UUID id,
            String code,
            String name,
            String description,
            DiscountType discountType,
            BigDecimal discountAmount,
            BigDecimal minimumBookingValue,
            BigDecimal maximumDiscount,
            LocalDate expiresOn,
            int eligibleServiceCount,
            int eligibleLocationCount
    ) {}

    public record CoverageDivisionView(
            UUID id,
            String name,
            String code,
            ServiceCoverageStatus status,
            long activeDistricts,
            long totalDistricts,
            long availableProviders
    ) {}

    public record PublicAnnouncementView(
            UUID id,
            String title,
            String body,
            Instant publishedAt
    ) {}
}
