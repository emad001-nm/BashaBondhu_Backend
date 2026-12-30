package com.bashabondhu.provider.application;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.api.ProviderPublicProfileView;
import com.bashabondhu.provider.api.ProviderPublicProfileView.*;
import com.bashabondhu.provider.api.PublicProviderView;
import com.bashabondhu.provider.api.PublicProviderView.PublicProviderReviewView;
import com.bashabondhu.provider.api.UpdateProviderProfileRequest;
import com.bashabondhu.provider.domain.ProviderPublicProfile;
import com.bashabondhu.provider.domain.ProviderPublicProfile.PortfolioImage;
import com.bashabondhu.provider.domain.ProviderPublicProfile.WorkingScheduleSlot;
import com.bashabondhu.provider.domain.ProviderPublicProfile.BlockedDate;
import com.bashabondhu.provider.persistence.ProviderPublicProfileRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ProviderResponseStatus;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.review.persistence.ProviderReviewResponseRepository;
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
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PublicProviderService {
    private static final List<BookingStatus> COMPLETED_STATUSES = List.of(
            BookingStatus.COMPLETED, BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED);

    private static final List<DayOfWeek> WEEK_ORDER = List.of(
            DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final CustomerReviewRepository reviews;
    private final ProviderReviewResponseRepository reviewResponses;
    private final ProviderAreaAvailabilityRepository areaAvailability;
    private final ServiceAreaCoverageRepository coverages;
    private final LocationRepository locations;
    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final WarrantyPolicyRepository warranties;
    private final ProviderPublicProfileRepository profiles;
    private final ProviderServiceCapabilityRepository capabilities;
    private final AdminAuditRepository audits;

    public PublicProviderService(UserAccountRepository users,
                                 BookingRepository bookings,
                                 CustomerReviewRepository reviews,
                                 ProviderReviewResponseRepository reviewResponses,
                                 ProviderAreaAvailabilityRepository areaAvailability,
                                 ServiceAreaCoverageRepository coverages,
                                 LocationRepository locations,
                                 ServiceOfferingRepository services,
                                 ServiceCategoryRepository categories,
                                 WarrantyPolicyRepository warranties,
                                 ProviderPublicProfileRepository profiles,
                                 ProviderServiceCapabilityRepository capabilities,
                                 AdminAuditRepository audits) {
        this.users = users;
        this.bookings = bookings;
        this.reviews = reviews;
        this.reviewResponses = reviewResponses;
        this.areaAvailability = areaAvailability;
        this.coverages = coverages;
        this.locations = locations;
        this.services = services;
        this.categories = categories;
        this.warranties = warranties;
        this.profiles = profiles;
        this.capabilities = capabilities;
        this.audits = audits;
    }

    public List<PublicProviderView> featured(UUID locationId, int limit) {
        return search(null, null, locationId, null, null, null, false, true, Pageable.ofSize(Math.max(1, Math.min(limit, 24))))
                .getContent();
    }

    public Page<PublicProviderView> search(String query,
                                           String categorySlug,
                                           UUID locationId,
                                           String skill,
                                           Double minRating,
                                           Integer minExperienceMonths,
                                           boolean availableOnly,
                                           boolean verifiedOnly,
                                           Pageable pageable) {
        List<UserAccount> candidateProviders = users.findByRoleAndStatusOrderByFullNameAsc(Role.PROVIDER, AccountStatus.ACTIVE);
        if (candidateProviders.isEmpty()) return Page.empty(pageable);

        List<UUID> candidateIds = candidateProviders.stream().map(UserAccount::getId).toList();
        Map<UUID, LocationNode> locationById = locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive)
                .collect(Collectors.toMap(LocationNode::getId, node -> node, (a, b) -> a));

        Set<UUID> matchingLocationIds = locationId == null ? Set.of() : collectLocationSubtree(locationId, locationById);

        Map<UUID, List<ProviderAreaAvailability>> availByProvider = areaAvailability.findByProviderIdInAndAvailableTrue(candidateIds).stream()
                .collect(Collectors.groupingBy(ProviderAreaAvailability::getProviderId));

        List<UserAccount> locationFilteredProviders = matchingLocationIds.isEmpty()
                ? candidateProviders
                : candidateProviders.stream()
                        .filter(p -> availByProvider.getOrDefault(p.getId(), List.of()).stream()
                                .anyMatch(a -> matchingLocationIds.contains(a.getLocationId())))
                        .toList();
        if (locationFilteredProviders.isEmpty()) return Page.empty(pageable);

        List<UUID> filteredIds = locationFilteredProviders.stream().map(UserAccount::getId).toList();
        ProviderCardBatch batch = loadCardBatch(filteredIds);

        String normQuery = normalize(query);
        String normCat = normalize(categorySlug);
        String normSkill = normalize(skill);

        List<PublicProviderView> results = new ArrayList<>();
        for (UserAccount provider : locationFilteredProviders) {
            List<ProviderAreaAvailability> areas = availByProvider.getOrDefault(provider.getId(), List.of());
            ProviderPublicProfile profile = batch.profileMap().get(provider.getId());
            PublicProviderView view = buildCardViewFromBatch(provider, profile, areas, locationById, batch);

            if (verifiedOnly && !view.verified()) continue;
            if (availableOnly && !view.bookingAvailable()) continue;

            int effectiveExpMonths = view.yearsOfExperience() != null
                    ? view.yearsOfExperience() * 12
                    : view.experienceMonths();
            if (minExperienceMonths != null && effectiveExpMonths < minExperienceMonths) continue;
            if (minRating != null && (view.averageRating() == null || view.averageRating() < minRating)) continue;

            if (normQuery != null) {
                String haystack = (view.displayName() + " " + String.join(" ", view.skills()) + " "
                        + String.join(" ", view.categories()) + " " + String.join(" ", view.serviceAreas())
                        + (profile != null && profile.getIntroduction() != null ? " " + profile.getIntroduction() : ""))
                        .toLowerCase(Locale.ROOT);
                if (!haystack.contains(normQuery)) continue;
            }

            if (normCat != null) {
                boolean matchesCategory = view.categories().stream()
                        .anyMatch(c -> c.toLowerCase(Locale.ROOT).contains(normCat));
                if (!matchesCategory) continue;
            }

            if (normSkill != null) {
                boolean matchesSkill = view.skills().stream()
                        .anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(normSkill));
                if (!matchesSkill) continue;
            }

            results.add(view);
        }

        results.sort(Comparator
                .comparing(PublicProviderView::bookingAvailable, Comparator.reverseOrder())
                .thenComparingLong(PublicProviderView::completedJobs).reversed()
                .thenComparing((PublicProviderView p) -> p.averageRating() == null ? 0.0 : p.averageRating(), Comparator.reverseOrder())
                .thenComparing(PublicProviderView::displayName, String.CASE_INSENSITIVE_ORDER));

        int total = results.size();
        int from = Math.min((int) pageable.getOffset(), total);
        int to = Math.min(from + pageable.getPageSize(), total);
        return new PageImpl<>(results.subList(from, to), pageable, total);
    }

    public List<PublicProviderView> providersForService(UUID serviceId, int limit) {
        ServiceOffering svc = services.findById(serviceId).orElse(null);
        if (svc == null) return List.of();
        Set<UUID> capableProviderIds = capabilities.findByServiceIdAndStatusAndEnabledTrue(serviceId, ProviderCapabilityStatus.APPROVED)
                .stream().map(item -> item.getProviderId()).collect(Collectors.toSet());
        if (capableProviderIds.isEmpty()) return List.of();

        List<UserAccount> activeProviders = users.findAllById(capableProviderIds).stream()
                .filter(u -> u.getRole() == Role.PROVIDER && u.getStatus() == AccountStatus.ACTIVE)
                .toList();
        if (activeProviders.isEmpty()) return List.of();

        List<UUID> activeIds = activeProviders.stream().map(UserAccount::getId).toList();
        Map<UUID, List<ProviderAreaAvailability>> availByProvider = areaAvailability.findByProviderIdInAndAvailableTrue(activeIds)
                .stream().collect(Collectors.groupingBy(ProviderAreaAvailability::getProviderId));

        List<UserAccount> withAreas = activeProviders.stream()
                .filter(p -> !availByProvider.getOrDefault(p.getId(), List.of()).isEmpty())
                .toList();
        if (withAreas.isEmpty()) return List.of();

        List<UUID> idsWithAreas = withAreas.stream().map(UserAccount::getId).toList();
        Map<UUID, LocationNode> locationById = locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive)
                .collect(Collectors.toMap(LocationNode::getId, node -> node, (a, b) -> a));
        ProviderCardBatch batch = loadCardBatch(idsWithAreas);

        List<PublicProviderView> result = new ArrayList<>();
        for (UserAccount provider : withAreas) {
            List<ProviderAreaAvailability> areas = availByProvider.getOrDefault(provider.getId(), List.of());
            result.add(buildCardViewFromBatch(provider, batch.profileMap().get(provider.getId()), areas, locationById, batch));
        }

        String targetSlug = svc.getCategorySlug().toLowerCase(Locale.ROOT);
        result.sort(Comparator
                .comparing((PublicProviderView p) -> p.categories().stream().anyMatch(c -> c.toLowerCase(Locale.ROOT).contains(targetSlug))).reversed()
                .thenComparing(PublicProviderView::bookingAvailable, Comparator.reverseOrder())
                .thenComparingLong(PublicProviderView::completedJobs).reversed()
                .thenComparing((PublicProviderView p) -> p.averageRating() == null ? 0.0 : p.averageRating(), Comparator.reverseOrder()));

        return result.stream().limit(limit).toList();
    }

    public PublicProviderView publicProfile(UUID id) {
        UserAccount provider = requireActiveProvider(id);
        Map<UUID, LocationNode> locationById = locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive)
                .collect(Collectors.toMap(LocationNode::getId, node -> node, (a, b) -> a));
        List<ProviderAreaAvailability> areas = areaAvailability.findByProviderIdAndAvailableTrue(provider.getId());
        ProviderCardBatch batch = loadCardBatch(List.of(provider.getId()));
        return buildCardViewFromBatch(provider, batch.profileMap().get(provider.getId()), areas, locationById, batch);
    }

    /**
     * Full public profile payload for Section 3.5 (/providers/:id).
     * Never returns private documents, NID data, phone numbers, email addresses, or internal verification records.
     */
    public ProviderPublicProfileView fullPublicProfile(UUID id) {
        UserAccount provider = requireActiveProvider(id);
        ProviderPublicProfile profile = profiles.findById(id).orElse(null);
        return assembleFullProfile(provider, profile, true);
    }

    public ProviderPublicProfileView ownProfile(UUID providerId) {
        UserAccount provider = users.findById(providerId)
                .filter(u -> u.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider account not found."));
        ProviderPublicProfile profile = profiles.findById(providerId).orElse(null);
        return assembleFullProfile(provider, profile, false);
    }

    @Transactional
    public ProviderPublicProfileView updateOwnProfile(UUID providerId, UpdateProviderProfileRequest request) {
        UserAccount provider = users.findById(providerId)
                .filter(u -> u.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider account not found."));
        ProviderPublicProfile profile = profiles.findById(providerId)
                .orElseGet(() -> new ProviderPublicProfile(providerId));

        List<WorkingScheduleSlot> slots = request.workingSchedule() == null ? List.of() :
                request.workingSchedule().stream()
                        .map(s -> new WorkingScheduleSlot(s.dayOfWeek(), s.startTime(), s.endTime(), s.breakStart(), s.breakEnd(), s.active()))
                        .toList();
        List<BlockedDate> blockedDates = request.blockedDates() == null ? List.of() :
                request.blockedDates().stream().map(d -> new BlockedDate(d.date(), d.holiday(), d.label())).toList();
        List<PortfolioImage> portfolio = request.portfolioImages() == null ? List.of() :
                request.portfolioImages().stream()
                        .map(item -> new PortfolioImage(item.itemId(), item.imageUrl(), item.title(),
                                item.description(), item.serviceCategory(), item.completedAt(), item.caption()))
                        .toList();

        profile.update(
                request.displayName(),
                request.photoUrl(),
                request.introduction(),
                request.yearsOfExperience(),
                request.educationTraining(),
                request.languages(),
                request.bookingAvailable(),
                request.skills(),
                slots,
                blockedDates,
                portfolio
        );
        profiles.save(profile);
        return assembleFullProfile(provider, profile, false);
    }

    @Transactional
    public void reviewPortfolioItem(UUID actorId, UUID providerId, UUID itemId,
                                    com.bashabondhu.provider.domain.PortfolioReviewStatus status,
                                    String reason, String remoteAddress) {
        if (status == com.bashabondhu.provider.domain.PortfolioReviewStatus.PENDING)
            throw new IllegalArgumentException("A reviewer must approve or reject a portfolio item.");
        ProviderPublicProfile profile = profiles.findById(providerId)
                .orElseThrow(() -> new NotFoundException("Provider profile not found."));
        PortfolioImage item = profile.getPortfolioImages().stream().filter(row -> itemId.equals(row.getItemId()))
                .findFirst().orElseThrow(() -> new NotFoundException("Portfolio item not found."));
        if (status == com.bashabondhu.provider.domain.PortfolioReviewStatus.REJECTED
                && (reason == null || reason.isBlank()))
            throw new IllegalArgumentException("A rejection reason is required.");
        String previous = item.getReviewStatus().name();
        profile.reviewPortfolio(itemId, status,
                status == com.bashabondhu.provider.domain.PortfolioReviewStatus.REJECTED ? reason.trim() : null);
        profiles.save(profile);
        audits.save(new AdminAuditRecord(actorId, "PROVIDER_PORTFOLIO_" + status.name(), "PROVIDER_PORTFOLIO",
                itemId.toString(), previous, status.name(), remoteAddress));
    }

    public String publicPortfolioImageKey(UUID providerId, UUID itemId) {
        ProviderPublicProfile profile = profiles.findById(providerId)
                .orElseThrow(() -> new NotFoundException("Provider profile not found."));
        PortfolioImage item = profile.getPortfolioImages().stream().filter(row -> itemId.equals(row.getItemId()))
                .findFirst().orElseThrow(() -> new NotFoundException("Portfolio item not found."));
        if (item.getReviewStatus() != com.bashabondhu.provider.domain.PortfolioReviewStatus.APPROVED)
            throw new NotFoundException("Portfolio image is not public.");
        if (item.getImageUrl() == null || !item.getImageUrl().startsWith("cloudinary:"))
            throw new NotFoundException("Portfolio image is not stored in Cloudinary.");
        return item.getImageUrl().substring(3);
    }

    private ProviderPublicProfileView assembleFullProfile(UserAccount provider, ProviderPublicProfile profile, boolean publicOnly) {
        Map<UUID, LocationNode> locationById = locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive)
                .collect(Collectors.toMap(LocationNode::getId, node -> node, (a, b) -> a));
        Map<UUID, ServiceAreaCoverage> covMap = coverages.findAll().stream()
                .collect(Collectors.toMap(ServiceAreaCoverage::getLocationId, c -> c, (a, b) -> a));
        Map<String, ServiceCategory> catBySlug = categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc()
                .stream().collect(Collectors.toMap(c -> c.getSlug().toLowerCase(Locale.ROOT), c -> c, (a, b) -> a));

        List<ProviderAreaAvailability> availableAreas = areaAvailability.findByProviderIdAndAvailableTrue(provider.getId());
        List<Booking> providerBookings = bookings.findByProviderIdOrderByScheduledAtDesc(provider.getId());
        List<Booking> completed = providerBookings.stream()
                .filter(b -> COMPLETED_STATUSES.contains(b.getStatus()))
                .toList();
        var providerCapabilities = capabilities.findByProviderIdOrderByUpdatedAtDesc(provider.getId()).stream()
                .filter(item -> item.getStatus() == ProviderCapabilityStatus.APPROVED && item.isEnabled())
                .toList();
        List<CustomerReview> publishedReviews = reviews.findByProviderIdAndVisibility(provider.getId(), ReviewVisibility.PUBLISHED)
                .stream()
                .sorted(Comparator.comparing(CustomerReview::getCreatedAt).reversed())
                .toList();

        // Batch-load only the service offerings referenced by this provider instead of scanning the full collection.
        Set<UUID> referencedServiceIds = new HashSet<>();
        completed.stream().map(Booking::getServiceId).filter(Objects::nonNull).forEach(referencedServiceIds::add);
        providerCapabilities.stream().map(item -> item.getServiceId()).filter(Objects::nonNull).forEach(referencedServiceIds::add);
        publishedReviews.stream().map(CustomerReview::getServiceId).filter(Objects::nonNull).forEach(referencedServiceIds::add);
        Map<UUID, ServiceOffering> serviceMap = referencedServiceIds.isEmpty() ? Map.of() :
                services.findAllById(referencedServiceIds).stream()
                        .collect(Collectors.toMap(ServiceOffering::getId, s -> s, (a, b) -> a));

        List<ServiceAreaSummary> serviceAreaSummaries = availableAreas.stream()
                .map(a -> locationById.get(a.getLocationId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(LocationNode::getId, n -> n, (a, b) -> a, LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparing(LocationNode::getName, String.CASE_INSENSITIVE_ORDER))
                .map(node -> new ServiceAreaSummary(
                        node.getId(),
                        node.getName(),
                        resolveCoverage(node, locationById, covMap).name()))
                .toList();

        List<ServiceOffering> workedServices = completed.stream()
                .map(Booking::getServiceId)
                .map(serviceMap::get)
                .filter(Objects::nonNull)
                .toList();

        List<ServiceOffering> approvedServices = providerCapabilities.stream()
                .map(item -> serviceMap.get(item.getServiceId())).filter(Objects::nonNull).toList();

        // Merge profile skills with services actually completed
        LinkedHashSet<String> mergedSkills = new LinkedHashSet<>();
        if (profile != null) mergedSkills.addAll(profile.getSkills());
        workedServices.stream().map(ServiceOffering::getName).forEach(mergedSkills::add);

        // Categories resolved from completed jobs
        List<CategorySummary> serviceCategories = java.util.stream.Stream.concat(workedServices.stream(), approvedServices.stream())
                .map(ServiceOffering::getCategorySlug)
                .distinct()
                .map(slug -> {
                    ServiceCategory cat = catBySlug.get(slug.toLowerCase(Locale.ROOT));
                    return new CategorySummary(slug, cat != null ? cat.getName() : readable(slug));
                })
                .toList();

        // Active warranties for services this provider performs (batched in one query)
        LocalDate today = LocalDate.now();
        Set<UUID> workedServiceIds = java.util.stream.Stream.concat(workedServices.stream(), approvedServices.stream())
                .map(ServiceOffering::getId).collect(Collectors.toCollection(LinkedHashSet::new));
        List<WarrantySummary> warrantyItems = workedServiceIds.isEmpty() ? List.of() :
                warranties.findAllByServiceIdInAndActiveTrueAndEffectiveFromLessThanEqual(workedServiceIds, today).stream()
                        .map(policy -> {
                            ServiceOffering svc = serviceMap.get(policy.getServiceId());
                            return new WarrantySummary(
                                    policy.getServiceId(),
                                    svc != null ? svc.getName() : "Home service",
                                    policy.getDurationDays(),
                                    policy.getTerms());
                        })
                        .toList();

        Double averageRating = publishedReviews.isEmpty() ? null :
                Math.round(publishedReviews.stream().mapToInt(CustomerReview::getRating).average().orElse(0.0) * 10.0) / 10.0;

        Map<Integer, Long> ratingBreakdown = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            final int s = star;
            ratingBreakdown.put(s, publishedReviews.stream().filter(r -> r.getRating() == s).count());
        }

        Set<UUID> customerIds = publishedReviews.stream().map(CustomerReview::getCustomerId).collect(Collectors.toSet());
        Map<UUID, String> reviewerNames = customerIds.isEmpty() ? Map.of() :
                users.findAllById(customerIds).stream()
                        .collect(Collectors.toMap(UserAccount::getId, u -> shortName(u.getFullName()), (a, b) -> a));

        List<CustomerReview> recentPublished = publishedReviews.stream().limit(20).toList();
        Set<UUID> reviewIds = recentPublished.stream().map(CustomerReview::getId).collect(Collectors.toSet());
        Map<UUID, String> approvedRepliesByReview = reviewIds.isEmpty() ? Map.of() :
                reviewResponses.findAllByReviewIdInAndStatus(reviewIds, ProviderResponseStatus.APPROVED).stream()
                        .collect(Collectors.toMap(r -> r.getReviewId(), r -> r.getBody(), (a, b) -> a));

        List<ProviderReviewView> reviewViews = recentPublished.stream()
                .map(r -> {
                    ServiceOffering s = serviceMap.get(r.getServiceId());
                    return new ProviderReviewView(
                            r.getId(),
                            reviewerNames.getOrDefault(r.getCustomerId(), "Verified customer"),
                            s != null ? s.getName() : "Home service",
                            r.getRating(),
                            r.getBody(),
                            approvedRepliesByReview.get(r.getId()),
                            r.getCreatedAt());
                })
                .toList();

        BigDecimal startingServicePrice = workedServices.stream()
                .filter(s -> s.getPricingMethod() == PricingMethod.FIXED_PRICE || s.getPricingMethod() == PricingMethod.STARTING_FROM)
                .map(ServiceOffering::getStartingPrice)
                .filter(Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(null);

        List<ScheduleDayView> scheduleViews = profile == null ? List.of() :
                profile.getWorkingSchedule().stream()
                        .sorted(Comparator.comparingInt(slot -> WEEK_ORDER.indexOf(slot.getDayOfWeek())))
                        .map(slot -> new ScheduleDayView(slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime(),
                                slot.getBreakStart(), slot.getBreakEnd(), slot.isActive()))
                        .toList();
        List<BlockedDateView> blockedDateViews = profile == null ? List.of() :
                profile.getBlockedDates().stream().map(day -> new BlockedDateView(day.getDate(), day.isHoliday(), day.getLabel())).toList();

        List<PortfolioItemView> portfolioViews = profile == null ? List.of() :
                profile.getPortfolioImages().stream()
                        .filter(img -> !publicOnly || img.getReviewStatus() == com.bashabondhu.provider.domain.PortfolioReviewStatus.APPROVED)
                        .map(img -> new PortfolioItemView(img.getItemId(), img.getImageUrl().startsWith("cloudinary:")
                                        ? "/api/v1/providers/" + provider.getId() + "/portfolio/" + img.getItemId() + "/image"
                                        : img.getImageUrl(), img.getTitle(),
                                img.getDescription(), img.getServiceCategory(), img.getCompletedAt(), img.getCaption(),
                                img.getReviewStatus(), img.getRejectionReason()))
                        .toList();

        String displayName = (profile != null && profile.getDisplayName() != null)
                ? profile.getDisplayName()
                : provider.getFullName();

        boolean profileAllowsBooking = profile == null || profile.isBookingAvailable();
        boolean hasActiveArea = !serviceAreaSummaries.isEmpty();
        boolean bookingAvailable = provider.getStatus() == AccountStatus.ACTIVE && profileAllowsBooking && hasActiveArea;
        String availabilityStatus = !profileAllowsBooking ? "PAUSED" : (hasActiveArea ? "AVAILABLE" : "UNAVAILABLE");
        long monthsSinceJoin = Math.max(0, ChronoUnit.DAYS.between(provider.getCreatedAt(), Instant.now()) / 30);

        return new ProviderPublicProfileView(
                provider.getId(),
                displayName,
                profile != null ? profile.getPhotoUrl() : null,
                provider.getStatus() == AccountStatus.ACTIVE,
                profile != null ? profile.getIntroduction() : null,
                mergedSkills.stream().limit(25).toList(),
                profile != null ? profile.getYearsOfExperience() : null,
                profile != null ? profile.getEducationTraining() : null,
                profile != null ? profile.getLanguages() : List.of(),
                (int) monthsSinceJoin,
                provider.getCreatedAt(),
                serviceCategories,
                serviceAreaSummaries,
                scheduleViews,
                blockedDateViews,
                averageRating,
                publishedReviews.size(),
                ratingBreakdown,
                completed.size(),
                startingServicePrice,
                reviewViews,
                portfolioViews,
                warrantyItems,
                bookingAvailable,
                availabilityStatus
        );
    }

    private record ProviderCardBatch(
            Map<UUID, ProviderPublicProfile> profileMap,
            Map<UUID, Long> completedCounts,
            Map<UUID, Set<UUID>> workedServiceIds,
            Map<UUID, List<UUID>> approvedServiceIds,
            Map<UUID, CustomerReviewRepository.ProviderReviewSummary> reviewSummaries,
            Map<UUID, ServiceOffering> serviceMap
    ) {}

    private ProviderCardBatch loadCardBatch(List<UUID> providerIds) {
        Map<UUID, ProviderPublicProfile> profileMap = profiles.findAllById(providerIds).stream()
                .collect(Collectors.toMap(ProviderPublicProfile::getProviderId, p -> p, (a, b) -> a));

        Map<UUID, Long> completedCounts = new HashMap<>();
        bookings.countByProviderIdsAndStatusIn(providerIds, COMPLETED_STATUSES)
                .forEach(row -> completedCounts.put(row.getProviderId(), row.getBookingCount()));

        Map<UUID, Set<UUID>> workedServiceIds = new HashMap<>();
        Set<UUID> allServiceIds = new HashSet<>();
        bookings.findDistinctServicesByProviderIdsAndStatusIn(providerIds, COMPLETED_STATUSES).forEach(row -> {
            workedServiceIds.computeIfAbsent(row.getProviderId(), ignored -> new LinkedHashSet<>()).add(row.getServiceId());
            allServiceIds.add(row.getServiceId());
        });

        Map<UUID, List<UUID>> approvedServiceIds = new HashMap<>();
        capabilities.findByProviderIdInAndStatusAndEnabledTrue(providerIds, ProviderCapabilityStatus.APPROVED).forEach(cap -> {
            approvedServiceIds.computeIfAbsent(cap.getProviderId(), ignored -> new ArrayList<>()).add(cap.getServiceId());
            allServiceIds.add(cap.getServiceId());
        });

        Map<UUID, CustomerReviewRepository.ProviderReviewSummary> reviewSummaries = new HashMap<>();
        reviews.summarizeByProviders(providerIds, ReviewVisibility.PUBLISHED)
                .forEach(row -> reviewSummaries.put(row.getProviderId(), row));

        Map<UUID, ServiceOffering> serviceMap = allServiceIds.isEmpty() ? Map.of() :
                services.findAllById(allServiceIds).stream()
                        .collect(Collectors.toMap(ServiceOffering::getId, s -> s, (a, b) -> a));

        return new ProviderCardBatch(profileMap, completedCounts, workedServiceIds, approvedServiceIds, reviewSummaries, serviceMap);
    }

    private PublicProviderView buildCardViewFromBatch(UserAccount provider,
                                                      ProviderPublicProfile profile,
                                                      List<ProviderAreaAvailability> areas,
                                                      Map<UUID, LocationNode> locationById,
                                                      ProviderCardBatch batch) {
        long completedJobs = batch.completedCounts().getOrDefault(provider.getId(), 0L);
        var reviewSummary = batch.reviewSummaries().get(provider.getId());
        Double averageRating = (reviewSummary == null || reviewSummary.getAverageRating() == null) ? null :
                Math.round(reviewSummary.getAverageRating() * 10.0) / 10.0;
        long reviewCount = reviewSummary == null ? 0L : reviewSummary.getReviewCount();

        List<String> serviceAreas = areas.stream()
                .map(area -> locationById.get(area.getLocationId()))
                .filter(Objects::nonNull)
                .map(LocationNode::getName)
                .distinct()
                .sorted()
                .toList();

        List<ServiceOffering> workedServices = batch.workedServiceIds().getOrDefault(provider.getId(), Set.of()).stream()
                .map(batch.serviceMap()::get)
                .filter(Objects::nonNull)
                .toList();
        List<ServiceOffering> approvedServices = batch.approvedServiceIds().getOrDefault(provider.getId(), List.of()).stream()
                .map(batch.serviceMap()::get)
                .filter(Objects::nonNull)
                .toList();

        LinkedHashSet<String> mergedSkills = new LinkedHashSet<>();
        if (profile != null) mergedSkills.addAll(profile.getSkills());
        workedServices.stream().map(ServiceOffering::getName).forEach(mergedSkills::add);
        approvedServices.stream().map(ServiceOffering::getName).forEach(mergedSkills::add);

        List<String> categorySlugs = java.util.stream.Stream.concat(workedServices.stream(), approvedServices.stream())
                .map(ServiceOffering::getCategorySlug)
                .distinct()
                .toList();

        BigDecimal startingServicePrice = approvedServices.stream()
                .filter(s -> s.getPricingMethod() == PricingMethod.FIXED_PRICE || s.getPricingMethod() == PricingMethod.STARTING_FROM)
                .map(ServiceOffering::getStartingPrice)
                .filter(Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(null);

        long monthsSinceJoin = Math.max(0, ChronoUnit.DAYS.between(provider.getCreatedAt(), Instant.now()) / 30);
        boolean profileAllowsBooking = profile == null || profile.isBookingAvailable();
        boolean bookingAvailable = provider.getStatus() == AccountStatus.ACTIVE && profileAllowsBooking && !areas.isEmpty();
        String availabilityStatus = !profileAllowsBooking ? "PAUSED" : (!areas.isEmpty() ? "AVAILABLE" : "UNAVAILABLE");
        String displayName = (profile != null && profile.getDisplayName() != null)
                ? profile.getDisplayName()
                : provider.getFullName();

        return new PublicProviderView(
                provider.getId(),
                displayName,
                profile != null ? profile.getPhotoUrl() : null,
                provider.getStatus() == AccountStatus.ACTIVE,
                provider.getCreatedAt(),
                profile != null ? profile.getYearsOfExperience() : null,
                (int) monthsSinceJoin,
                availabilityStatus,
                bookingAvailable,
                averageRating,
                (int) reviewCount,
                (int) completedJobs,
                startingServicePrice,
                serviceAreas,
                categorySlugs,
                mergedSkills.stream().limit(6).toList(),
                List.of()
        );
    }

    private PublicProviderView buildCardView(UserAccount provider,
                                             ProviderPublicProfile profile,
                                             List<ProviderAreaAvailability> areas,
                                             Map<UUID, LocationNode> locationById,
                                             Map<UUID, ServiceOffering> serviceMap,
                                             boolean includeReviews) {
        List<Booking> providerBookings = bookings.findByProviderIdOrderByScheduledAtDesc(provider.getId());
        List<Booking> completed = providerBookings.stream()
                .filter(b -> COMPLETED_STATUSES.contains(b.getStatus()))
                .toList();

        List<CustomerReview> publishedReviews = reviews.findByProviderIdAndVisibility(provider.getId(), ReviewVisibility.PUBLISHED);
        Double averageRating = publishedReviews.isEmpty() ? null :
                Math.round(publishedReviews.stream().mapToInt(CustomerReview::getRating).average().orElse(0.0) * 10.0) / 10.0;

        List<String> serviceAreas = areas.stream()
                .map(area -> locationById.get(area.getLocationId()))
                .filter(Objects::nonNull)
                .map(LocationNode::getName)
                .distinct()
                .sorted()
                .toList();

        List<ServiceOffering> workedServices = completed.stream()
                .map(Booking::getServiceId)
                .map(serviceMap::get)
                .filter(Objects::nonNull)
                .toList();
        List<ServiceOffering> approvedServices = capabilities.findByProviderIdOrderByUpdatedAtDesc(provider.getId()).stream()
                .filter(item -> item.getStatus() == ProviderCapabilityStatus.APPROVED && item.isEnabled())
                .map(item -> serviceMap.get(item.getServiceId())).filter(Objects::nonNull).toList();

        LinkedHashSet<String> mergedSkills = new LinkedHashSet<>();
        if (profile != null) mergedSkills.addAll(profile.getSkills());
        workedServices.stream().map(ServiceOffering::getName).forEach(mergedSkills::add);
        approvedServices.stream().map(ServiceOffering::getName).forEach(mergedSkills::add);

        List<String> categorySlugs = java.util.stream.Stream.concat(workedServices.stream(), approvedServices.stream())
                .map(ServiceOffering::getCategorySlug)
                .distinct()
                .toList();

        BigDecimal startingServicePrice = approvedServices.stream()
                .filter(s -> s.getPricingMethod() == PricingMethod.FIXED_PRICE || s.getPricingMethod() == PricingMethod.STARTING_FROM)
                .map(ServiceOffering::getStartingPrice)
                .filter(Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(null);

        long monthsSinceJoin = Math.max(0, ChronoUnit.DAYS.between(provider.getCreatedAt(), Instant.now()) / 30);
        boolean profileAllowsBooking = profile == null || profile.isBookingAvailable();
        boolean bookingAvailable = provider.getStatus() == AccountStatus.ACTIVE && profileAllowsBooking && !areas.isEmpty();
        String availabilityStatus = !profileAllowsBooking ? "PAUSED" : (!areas.isEmpty() ? "AVAILABLE" : "UNAVAILABLE");
        String displayName = (profile != null && profile.getDisplayName() != null)
                ? profile.getDisplayName()
                : provider.getFullName();

        List<PublicProviderReviewView> recentReviews = List.of();
        if (includeReviews && !publishedReviews.isEmpty()) {
            Set<UUID> customerIds = publishedReviews.stream().map(CustomerReview::getCustomerId).collect(Collectors.toSet());
            Map<UUID, String> reviewerNames = users.findAllById(customerIds).stream()
                    .collect(Collectors.toMap(UserAccount::getId, u -> shortName(u.getFullName()), (a, b) -> a));
            recentReviews = publishedReviews.stream()
                    .sorted(Comparator.comparing(CustomerReview::getCreatedAt).reversed())
                    .limit(6)
                    .map(r -> {
                        ServiceOffering s = serviceMap.get(r.getServiceId());
                        return new PublicProviderReviewView(
                                r.getId(),
                                reviewerNames.getOrDefault(r.getCustomerId(), "Verified customer"),
                                s != null ? s.getName() : "Home service",
                                r.getRating(),
                                r.getBody(),
                                r.getCreatedAt());
                    })
                    .toList();
        }

        return new PublicProviderView(
                provider.getId(),
                displayName,
                profile != null ? profile.getPhotoUrl() : null,
                provider.getStatus() == AccountStatus.ACTIVE,
                provider.getCreatedAt(),
                profile != null ? profile.getYearsOfExperience() : null,
                (int) monthsSinceJoin,
                availabilityStatus,
                bookingAvailable,
                averageRating,
                publishedReviews.size(),
                completed.size(),
                startingServicePrice,
                serviceAreas,
                categorySlugs,
                mergedSkills.stream().limit(6).toList(),
                recentReviews
        );
    }

    private UserAccount requireActiveProvider(UUID id) {
        return users.findById(id)
                .filter(user -> user.getRole() == Role.PROVIDER && user.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("Provider profile not found."));
    }

    private ServiceCoverageStatus resolveCoverage(LocationNode node,
                                                  Map<UUID, LocationNode> byId,
                                                  Map<UUID, ServiceAreaCoverage> covMap) {
        LocationNode cursor = node;
        while (cursor != null) {
            ServiceAreaCoverage rule = covMap.get(cursor.getId());
            if (rule != null) return rule.getStatus();
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return ServiceCoverageStatus.NOT_AVAILABLE;
    }

    private Set<UUID> collectLocationSubtree(UUID rootId, Map<UUID, LocationNode> byId) {
        Set<UUID> result = new LinkedHashSet<>();
        result.add(rootId);
        Map<UUID, List<UUID>> children = new HashMap<>();
        byId.values().forEach(node -> {
            if (node.getParentId() != null) {
                children.computeIfAbsent(node.getParentId(), ignored -> new ArrayList<>()).add(node.getId());
            }
        });
        Deque<UUID> queue = new ArrayDeque<>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            for (UUID child : children.getOrDefault(current, List.of())) {
                if (result.add(child)) queue.add(child);
            }
        }
        return result;
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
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

    public static String shortName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Customer";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0];
        return parts[0] + " " + Character.toUpperCase(parts[1].charAt(0)) + ".";
    }
}
