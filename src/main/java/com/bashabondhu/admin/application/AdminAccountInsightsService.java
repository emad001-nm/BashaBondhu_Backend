package com.bashabondhu.admin.application;

import com.bashabondhu.admin.api.AdminAccountInsightsView;
import com.bashabondhu.admin.api.AdminAccountInsightsView.BookingStats;
import com.bashabondhu.admin.api.AdminAccountInsightsView.BookingSummary;
import com.bashabondhu.admin.api.AdminAccountInsightsView.ComplaintStats;
import com.bashabondhu.admin.api.AdminAccountInsightsView.ComplaintSummary;
import com.bashabondhu.admin.api.AdminAccountInsightsView.ProviderPerformance;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.domain.ProviderServiceCapability;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminAccountInsightsService {
    private static final Set<BookingStatus> ACTIVE_STATUSES = Set.of(
            BookingStatus.ACTIVE,
            BookingStatus.PROVIDER_ASSIGNED,
            BookingStatus.PROVIDER_ON_THE_WAY,
            BookingStatus.ARRIVED,
            BookingStatus.IN_PROGRESS);
    private static final Set<BookingStatus> COMPLETED_STATUSES = Set.of(
            BookingStatus.COMPLETED,
            BookingStatus.CUSTOMER_CONFIRMED,
            BookingStatus.CLOSED);
    private static final Set<BookingStatus> CANCELLED_STATUSES = Set.of(
            BookingStatus.CANCELLED,
            BookingStatus.REJECTED,
            BookingStatus.EXPIRED);
    private static final Set<DisputeStatus> OPEN_DISPUTE_STATUSES = Set.of(
            DisputeStatus.OPEN,
            DisputeStatus.UNDER_REVIEW,
            DisputeStatus.AWAITING_EVIDENCE);

    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final DisputeCaseRepository disputes;
    private final AdminAuditRepository audits;
    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ProviderAreaAvailabilityRepository areaAvailability;
    private final LocationRepository locations;
    private final CustomerReviewRepository reviews;

    public AdminAccountInsightsService(UserAccountRepository users,
                                       BookingRepository bookings,
                                       DisputeCaseRepository disputes,
                                       AdminAuditRepository audits,
                                       ServiceOfferingRepository services,
                                       ServiceCategoryRepository categories,
                                       ProviderServiceCapabilityRepository capabilities,
                                       ProviderAreaAvailabilityRepository areaAvailability,
                                       LocationRepository locations,
                                       CustomerReviewRepository reviews) {
        this.users = users;
        this.bookings = bookings;
        this.disputes = disputes;
        this.audits = audits;
        this.services = services;
        this.categories = categories;
        this.capabilities = capabilities;
        this.areaAvailability = areaAvailability;
        this.locations = locations;
        this.reviews = reviews;
    }

    public AdminAccountInsightsView forUser(UUID userId) {
        UserAccount account = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found."));
        return build(account);
    }

    public AdminAccountInsightsView forProvider(UUID providerId) {
        UserAccount account = users.findById(providerId)
                .orElseThrow(() -> new NotFoundException("Provider not found."));
        if (account.getRole() != Role.PROVIDER) {
            throw new NotFoundException("Provider not found.");
        }
        return build(account);
    }

    private AdminAccountInsightsView build(UserAccount account) {
        UUID userId = account.getId();
        boolean isProvider = account.getRole() == Role.PROVIDER;
        boolean isCustomer = account.getRole() == Role.CUSTOMER;

        List<Booking> accountBookings = isProvider
                ? bookings.findByProviderIdOrderByScheduledAtDesc(userId)
                : isCustomer
                    ? bookings.findByCustomerIdOrderByScheduledAtDesc(userId)
                    : List.of();

        List<DisputeCase> accountDisputes = isProvider
                ? disputes.findByProviderIdOrderByCreatedAtDesc(userId)
                : isCustomer
                    ? disputes.findByCustomerIdOrderByCreatedAtDesc(userId)
                    : List.of();

        List<AdminAuditRecord> recentAudits = audits
                .findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc("USER", userId.toString(), PageRequest.of(0, 20))
                .getContent();

        long completed = 0;
        long active = 0;
        long cancelled = 0;
        long disputed = 0;
        BigDecimal totalValue = BigDecimal.ZERO;
        Set<UUID> serviceIds = new HashSet<>();

        for (Booking booking : accountBookings) {
            BookingStatus status = booking.getStatus();
            if (COMPLETED_STATUSES.contains(status)) completed++;
            else if (ACTIVE_STATUSES.contains(status)) active++;
            else if (CANCELLED_STATUSES.contains(status)) cancelled++;
            else if (status == BookingStatus.DISPUTED) disputed++;

            if (!CANCELLED_STATUSES.contains(status) && booking.getBookingValue() != null) {
                totalValue = totalValue.add(booking.getBookingValue());
            }
            if (booking.getServiceId() != null) {
                serviceIds.add(booking.getServiceId());
            }
        }

        List<ProviderServiceCapability> providerCapabilities = isProvider
                ? capabilities.findByProviderIdOrderByUpdatedAtDesc(userId)
                : List.of();
        for (ProviderServiceCapability cap : providerCapabilities) {
            if (cap.getServiceId() != null) serviceIds.add(cap.getServiceId());
        }

        Map<UUID, ServiceOffering> serviceMap = serviceIds.isEmpty() ? Map.of() :
                services.findAllById(serviceIds).stream()
                        .collect(Collectors.toMap(ServiceOffering::getId, s -> s, (a, b) -> a));

        List<BookingSummary> recentBookingViews = accountBookings.stream()
                .limit(8)
                .map(b -> {
                    ServiceOffering svc = b.getServiceId() == null ? null : serviceMap.get(b.getServiceId());
                    String label = svc != null ? svc.getName()
                            : (b.getProblemTitle() != null ? b.getProblemTitle() : "Home Service");
                    return new BookingSummary(
                            b.getId(), b.getBookingReference(), label, b.getStatus().name(),
                            b.getBookingValue(), b.getScheduledAt(), b.getCancellationReason());
                })
                .toList();

        long openComplaints = accountDisputes.stream()
                .filter(d -> OPEN_DISPUTE_STATUSES.contains(d.getStatus()))
                .count();
        long resolvedComplaints = accountDisputes.size() - openComplaints;
        List<ComplaintSummary> recentComplaintViews = accountDisputes.stream()
                .limit(6)
                .map(d -> new ComplaintSummary(
                        d.getId(), d.getCaseReference(), d.getKind().name(), d.getCategory(),
                        d.getStatus().name(), d.getDescription(), d.getCreatedAt()))
                .toList();

        List<String> categoryLabels = List.of();
        List<String> areaLabels = List.of();
        ProviderPerformance performance = null;

        if (isProvider) {
            categoryLabels = resolveProviderCategories(providerCapabilities, serviceMap);
            areaLabels = resolveProviderAreas(userId);

            List<CustomerReview> publishedReviews = reviews
                    .findByProviderIdAndVisibility(userId, ReviewVisibility.PUBLISHED);
            BigDecimal averageRating = publishedReviews.isEmpty() ? null :
                    BigDecimal.valueOf(publishedReviews.stream()
                            .mapToInt(CustomerReview::getRating)
                            .average()
                            .orElse(0.0)).setScale(2, RoundingMode.HALF_UP);

            performance = new ProviderPerformance(
                    completed, cancelled, accountBookings.size(), averageRating, publishedReviews.size());
        }

        List<String> signals = buildSignals(account, cancelled, openComplaints, accountDisputes.size(),
                recentAudits, performance);

        return new AdminAccountInsightsView(
                userId,
                account.getRole().name(),
                new BookingStats(accountBookings.size(), completed, active, cancelled, disputed, totalValue),
                recentBookingViews,
                new ComplaintStats(accountDisputes.size(), openComplaints, resolvedComplaints),
                recentComplaintViews,
                signals,
                categoryLabels,
                areaLabels,
                performance);
    }

    private List<String> resolveProviderCategories(List<ProviderServiceCapability> caps,
                                                   Map<UUID, ServiceOffering> serviceMap) {
        if (caps.isEmpty()) return List.of();
        Map<String, String> categoryNameBySlug = categories.findAll().stream()
                .collect(Collectors.toMap(
                        c -> c.getSlug().toLowerCase(Locale.ROOT),
                        ServiceCategory::getName,
                        (a, b) -> a));
        Set<String> labels = new LinkedHashSet<>();
        for (ProviderServiceCapability cap : caps) {
            ServiceOffering svc = cap.getServiceId() == null ? null : serviceMap.get(cap.getServiceId());
            if (svc == null) continue;
            String categoryName = categoryNameBySlug.getOrDefault(
                    svc.getCategorySlug().toLowerCase(Locale.ROOT), svc.getName());
            if (cap.getStatus() == ProviderCapabilityStatus.APPROVED && cap.isEnabled()) {
                labels.add(categoryName);
            } else if (cap.getStatus() == ProviderCapabilityStatus.PENDING) {
                labels.add(categoryName + " (Pending)");
            }
        }
        return List.copyOf(labels);
    }

    private List<String> resolveProviderAreas(UUID providerId) {
        List<ProviderAreaAvailability> rows = areaAvailability.findByProviderIdAndAvailableTrue(providerId);
        if (rows.isEmpty()) return List.of();
        Set<UUID> locationIds = rows.stream()
                .map(ProviderAreaAvailability::getLocationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (locationIds.isEmpty()) return List.of();
        return locations.findAllById(locationIds).stream()
                .map(LocationNode::getName)
                .distinct()
                .sorted()
                .toList();
    }

    private List<String> buildSignals(UserAccount account,
                                      long cancelled,
                                      long openComplaints,
                                      int totalComplaints,
                                      List<AdminAuditRecord> recentAudits,
                                      ProviderPerformance performance) {
        List<String> signals = new ArrayList<>();
        if (account.getStatus() == AccountStatus.SUSPENDED) {
            signals.add("Account is currently suspended and restricted from platform access.");
        }
        if (cancelled >= 2) {
            signals.add("Repeated cancellations detected (" + cancelled + " cancelled bookings).");
        }
        if (openComplaints >= 1) {
            signals.add(openComplaints + " open complaint/dispute case(s) awaiting resolution.");
        } else if (totalComplaints >= 2) {
            signals.add("Multiple historical complaints recorded (" + totalComplaints + " cases).");
        }
        long statusChanges = recentAudits.stream()
                .filter(a -> a.getActionType() != null && (
                        a.getActionType().contains("STATUS")
                                || a.getActionType().contains("ROLE")
                                || a.getActionType().contains("SUSPEND")))
                .count();
        if (statusChanges >= 2) {
            signals.add("Multiple account access changes recorded (" + statusChanges + " events).");
        }
        if (performance != null && performance.averageRating() != null
                && performance.averageRating().compareTo(new BigDecimal("3.00")) < 0) {
            signals.add("Low average customer rating (" + performance.averageRating() + " / 5).");
        }
        return signals;
    }
}
