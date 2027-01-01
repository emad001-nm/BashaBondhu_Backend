package com.bashabondhu.admin.application;

import com.bashabondhu.access.domain.UserAccessRole;
import com.bashabondhu.admin.api.*;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.application.AppsScriptOtpSender;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import com.bashabondhu.commission.persistence.CommissionLedgerRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentTransaction;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import com.bashabondhu.payout.domain.PayoutRequest;
import com.bashabondhu.payout.domain.PayoutStatus;
import com.bashabondhu.payout.persistence.PayoutRepository;
import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundStatus;
import com.bashabondhu.refund.persistence.RefundRequestRepository;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.security.AuthAuthorityCache;
import com.bashabondhu.support.persistence.SupportTicketRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class AdminService {
    private static final Set<BookingStatus> ACTIVE_BOOKING_STATUSES = Set.of(
            BookingStatus.ACTIVE,
            BookingStatus.PROVIDER_ASSIGNED,
            BookingStatus.PROVIDER_ON_THE_WAY,
            BookingStatus.ARRIVED,
            BookingStatus.IN_PROGRESS);
    private static final Set<BookingStatus> COMPLETED_BOOKING_STATUSES = Set.of(
            BookingStatus.COMPLETED,
            BookingStatus.CUSTOMER_CONFIRMED,
            BookingStatus.CLOSED);
    private static final Set<BookingStatus> CANCELLED_BOOKING_STATUSES = Set.of(
            BookingStatus.CANCELLED,
            BookingStatus.REJECTED,
            BookingStatus.EXPIRED);
    private static final Set<PaymentStatus> PAID_PAYMENT_STATUSES = Set.of(
            PaymentStatus.PAID,
            PaymentStatus.SUCCEEDED);
    private static final Set<PayoutStatus> PENDING_PAYOUT_STATUSES = Set.of(
            PayoutStatus.REQUESTED,
            PayoutStatus.UNDER_REVIEW,
            PayoutStatus.APPROVED,
            PayoutStatus.PROCESSING);
    private static final Set<PayoutStatus> COMPLETED_PAYOUT_STATUSES = Set.of(
            PayoutStatus.PAID,
            PayoutStatus.COMPLETED);
    private static final Set<DisputeStatus> OPEN_DISPUTE_STATUSES = Set.of(
            DisputeStatus.OPEN,
            DisputeStatus.UNDER_REVIEW,
            DisputeStatus.AWAITING_EVIDENCE);

    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final BookingRepository bookings;
    private final LocationRepository locations;
    private final PaymentTransactionRepository payments;
    private final CommissionLedgerRepository commissions;
    private final PayoutRepository payouts;
    private final RefundRequestRepository refunds;
    private final DisputeCaseRepository disputes;
    private final SupportTicketRepository supportTickets;
    private final CustomerReviewRepository reviews;
    private final MongoTemplate mongo;
    private final Executor overviewQueryExecutor;
    private final AuthAuthorityCache authorityCache;
    private final PasswordEncoder passwordEncoder;
    private final AppsScriptOtpSender mailSender;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String PWD_UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String PWD_LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String PWD_DIGITS = "23456789";
    private static final String PWD_SYMBOLS = "!@#$%^&*_-";
    private static final String PWD_ALL = PWD_UPPER + PWD_LOWER + PWD_DIGITS + PWD_SYMBOLS;

    public AdminService(UserAccountRepository users,
                        AdminAuditRepository audits,
                        ServiceOfferingRepository services,
                        ServiceCategoryRepository categories,
                        BookingRepository bookings,
                        LocationRepository locations,
                        PaymentTransactionRepository payments,
                        CommissionLedgerRepository commissions,
                        PayoutRepository payouts,
                        RefundRequestRepository refunds,
                        DisputeCaseRepository disputes,
                        SupportTicketRepository supportTickets,
                        CustomerReviewRepository reviews,
                        MongoTemplate mongo,
                        @Qualifier("adminOverviewQueryExecutor") Executor overviewQueryExecutor,
                        AuthAuthorityCache authorityCache,
                        PasswordEncoder passwordEncoder,
                        AppsScriptOtpSender mailSender) {
        this.users = users;
        this.audits = audits;
        this.services = services;
        this.categories = categories;
        this.bookings = bookings;
        this.locations = locations;
        this.payments = payments;
        this.commissions = commissions;
        this.payouts = payouts;
        this.refunds = refunds;
        this.disputes = disputes;
        this.supportTickets = supportTickets;
        this.reviews = reviews;
        this.mongo = mongo;
        this.overviewQueryExecutor = overviewQueryExecutor;
        this.authorityCache = authorityCache;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
    }

    @Cacheable(cacheNames = "admin-overview")
    public AdminOverviewView overview() {
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        var roleStatusFuture = overviewQuery(users::roleStatusCounts);
        var registrationFuture = overviewQuery(() -> users.registrationTrend(currentMonth
                .minusMonths(11).atDay(1).atStartOfDay()));
        var categoryPopularityFuture = overviewQuery(services::categoryPopularity);
        var activeCategoriesFuture = overviewQuery(categories::countByActiveTrue);
        var activeServicesFuture = overviewQuery(services::countByActiveTrue);
        // Fetch only the exact fields needed for overview metrics & charts to slash MongoDB wire transfer & deserialization.
        var allBookingsFuture = overviewQuery(() -> projectedFind(Booking.class,
                "status", "booking_value", "provider_id", "created_at", "location_id"));
        var allLocationsFuture = overviewQuery(() -> projectedFind(LocationNode.class,
                "parent_id", "name", "level", "active"));
        var allPaymentsFuture = overviewQuery(() -> projectedFind(PaymentTransaction.class,
                "payment_method", "status", "created_at", "amount"));
        var allCommissionsFuture = overviewQuery(() -> projectedFind(CommissionLedgerEntry.class,
                "commission_amount", "provider_earnings"));
        var allPayoutsFuture = overviewQuery(() -> projectedFind(PayoutRequest.class,
                "status", "amount"));
        var allRefundsFuture = overviewQuery(() -> projectedFind(RefundRequest.class,
                "status", "amount"));
        var allDisputesFuture = overviewQuery(() -> projectedFind(DisputeCase.class,
                "status"));
        var supportCountFuture = overviewQuery(supportTickets::count);
        var allReviewsFuture = overviewQuery(() -> projectedFind(CustomerReview.class,
                "visibility", "rating"));

        // User statistics
        Map<Role, Long> roleCounts = new HashMap<>();
        Map<AccountStatus, Long> accountStatusCounts = new HashMap<>();
        Map<String, Long> roleStatusCounts = new HashMap<>();
        for (var row : roleStatusFuture.join()) {
            roleCounts.merge(row.getRole(), row.getTotal(), Long::sum);
            accountStatusCounts.merge(row.getStatus(), row.getTotal(), Long::sum);
            roleStatusCounts.put(row.getRole().name() + ":" + row.getStatus().name(), row.getTotal());
        }
        var userMetrics = new AdminOverviewView.UserMetrics(
                roleCounts.getOrDefault(Role.CUSTOMER, 0L),
                roleCounts.getOrDefault(Role.PROVIDER, 0L),
                count(roleStatusCounts, Role.PROVIDER, AccountStatus.ACTIVE),
                count(roleStatusCounts, Role.PROVIDER, AccountStatus.PENDING_VERIFICATION),
                count(roleStatusCounts, Role.PROVIDER, AccountStatus.SUSPENDED),
                roleCounts.getOrDefault(Role.SERVICE_MANAGER, 0L),
                roleCounts.getOrDefault(Role.REGIONAL_OPERATOR, 0L),
                roleCounts.getOrDefault(Role.SUPPORT_AGENT, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.ACTIVE, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.INACTIVE, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.SUSPENDED, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.PENDING_VERIFICATION, 0L));

        // Booking statistics & booking-derived trends
        List<Booking> allBookings = allBookingsFuture.join();
        long pendingBookings = 0, confirmedBookings = 0, activeBookings = 0,
                completedBookings = 0, cancelledBookings = 0, disputedBookings = 0;
        BigDecimal totalBookingValue = BigDecimal.ZERO;
        BigDecimal completedServiceValue = BigDecimal.ZERO;
        Map<String, Long> monthlyBookingCounts = new HashMap<>();
        Map<String, BigDecimal> monthlyCompletedFallbackRevenue = new HashMap<>();
        Map<UUID, Long> providerCompletedCounts = new HashMap<>();

        List<LocationNode> allLocations = allLocationsFuture.join();
        Map<UUID, LocationNode> locationById = allLocations.stream()
                .collect(Collectors.toMap(LocationNode::getId, node -> node, (a, b) -> a));
        Map<String, Long> divisionDemandCounts = new HashMap<>();

        for (Booking booking : allBookings) {
            BookingStatus st = booking.getStatus();
            BigDecimal value = booking.getBookingValue() == null ? BigDecimal.ZERO : booking.getBookingValue();
            if (st == BookingStatus.PENDING) pendingBookings++;
            else if (st == BookingStatus.CONFIRMED) confirmedBookings++;
            else if (ACTIVE_BOOKING_STATUSES.contains(st)) activeBookings++;
            else if (COMPLETED_BOOKING_STATUSES.contains(st)) {
                completedBookings++;
                completedServiceValue = completedServiceValue.add(value);
                if (booking.getProviderId() != null) {
                    providerCompletedCounts.merge(booking.getProviderId(), 1L, Long::sum);
                }
            } else if (CANCELLED_BOOKING_STATUSES.contains(st)) cancelledBookings++;
            else if (st == BookingStatus.DISPUTED) disputedBookings++;

            if (!CANCELLED_BOOKING_STATUSES.contains(st)) {
                totalBookingValue = totalBookingValue.add(value);
            }
            if (booking.getCreatedAt() != null) {
                YearMonth ym = YearMonth.from(booking.getCreatedAt().atZone(ZoneOffset.UTC));
                monthlyBookingCounts.merge(ym.toString(), 1L, Long::sum);
                if (COMPLETED_BOOKING_STATUSES.contains(st)) {
                    monthlyCompletedFallbackRevenue.merge(ym.toString(), value, BigDecimal::add);
                }
            }
            String divisionName = resolveDivisionName(booking.getLocationId(), locationById);
            if (divisionName != null) {
                divisionDemandCounts.merge(divisionName, 1L, Long::sum);
            }
        }
        var bookingMetrics = new AdminOverviewView.BookingMetrics(
                (long) allBookings.size(), pendingBookings, confirmedBookings,
                activeBookings, completedBookings, cancelledBookings, disputedBookings);

        // Financial statistics
        List<PaymentTransaction> allPayments = allPaymentsFuture.join();
        Map<String, BigDecimal> monthlyPaidRevenue = new HashMap<>();
        Map<String, Long> paymentMethodCounts = new HashMap<>();
        for (PaymentTransaction payment : allPayments) {
            String method = (payment.getPaymentMethod() == null || payment.getPaymentMethod().isBlank())
                    ? "Other"
                    : payment.getPaymentMethod().trim();
            paymentMethodCounts.merge(method, 1L, Long::sum);
            if (PAID_PAYMENT_STATUSES.contains(payment.getStatus()) && payment.getCreatedAt() != null && payment.getAmount() != null) {
                YearMonth ym = YearMonth.from(payment.getCreatedAt().atZone(ZoneOffset.UTC));
                monthlyPaidRevenue.merge(ym.toString(), payment.getAmount(), BigDecimal::add);
            }
        }

        List<CommissionLedgerEntry> allCommissions = allCommissionsFuture.join();
        BigDecimal platformCommission = allCommissions.stream()
                .map(CommissionLedgerEntry::getCommissionAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal providerEarnings = allCommissions.stream()
                .map(CommissionLedgerEntry::getProviderEarnings)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<RefundRequest> allRefunds = allRefundsFuture.join();
        BigDecimal totalRefunds = allRefunds.stream()
                .filter(r -> r.getStatus() == RefundStatus.COMPLETED)
                .map(RefundRequest::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PayoutRequest> allPayouts = allPayoutsFuture.join();
        BigDecimal pendingPayouts = allPayouts.stream()
                .filter(p -> PENDING_PAYOUT_STATUSES.contains(p.getStatus()))
                .map(PayoutRequest::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal completedPayouts = allPayouts.stream()
                .filter(p -> COMPLETED_PAYOUT_STATUSES.contains(p.getStatus()))
                .map(PayoutRequest::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        var financialMetrics = new AdminOverviewView.FinancialMetrics(
                totalBookingValue, completedServiceValue, platformCommission,
                providerEarnings, totalRefunds, pendingPayouts, completedPayouts);

        // Platform statistics
        long activeLocations = allLocations.stream().filter(LocationNode::isActive).count();
        long openDisputes = allDisputesFuture.join().stream()
                .map(DisputeCase::getStatus)
                .filter(OPEN_DISPUTE_STATUSES::contains)
                .count();
        List<CustomerReview> publishedReviews = allReviewsFuture.join().stream()
                .filter(r -> r.getVisibility() == ReviewVisibility.PUBLISHED)
                .toList();
        BigDecimal averageRating = publishedReviews.isEmpty() ? null :
                BigDecimal.valueOf(publishedReviews.stream().mapToInt(CustomerReview::getRating).average().orElse(0.0))
                        .setScale(2, RoundingMode.HALF_UP);

        var platformMetrics = new AdminOverviewView.PlatformMetrics(
                activeCategoriesFuture.join(),
                activeServicesFuture.join(),
                activeLocations,
                supportCountFuture.join(),
                openDisputes,
                averageRating);

        // Build all 8 trend & breakdown charts
        DateTimeFormatter monthLabel = DateTimeFormatter.ofPattern("MMM yy");
        Map<String, Long> registrations = new HashMap<>();
        registrationFuture.join().forEach(row -> {
            int yearMonth = row.getYearMonth().intValue();
            registrations.put(YearMonth.of(yearMonth / 100, yearMonth % 100).toString(), row.getCountValue());
        });

        List<AdminOverviewView.ChartPoint> monthlyBookingsChart = new ArrayList<>();
        List<AdminOverviewView.ChartPoint> monthlyRevenueChart = new ArrayList<>();
        List<AdminOverviewView.ChartPoint> registrationPoints = new ArrayList<>();
        Map<String, BigDecimal> revenueSource = monthlyPaidRevenue.isEmpty()
                ? monthlyCompletedFallbackRevenue
                : monthlyPaidRevenue;

        for (int offset = 11; offset >= 0; offset--) {
            YearMonth month = currentMonth.minusMonths(offset);
            String key = month.toString();
            String label = month.format(monthLabel);
            monthlyBookingsChart.add(new AdminOverviewView.ChartPoint(
                    label, BigDecimal.valueOf(monthlyBookingCounts.getOrDefault(key, 0L))));
            monthlyRevenueChart.add(new AdminOverviewView.ChartPoint(
                    label, revenueSource.getOrDefault(key, BigDecimal.ZERO)));
            registrationPoints.add(new AdminOverviewView.ChartPoint(
                    label, BigDecimal.valueOf(registrations.getOrDefault(key, 0L))));
        }

        List<AdminOverviewView.ChartPoint> categoryPoints = categoryPopularityFuture.join().stream()
                .map(row -> new AdminOverviewView.ChartPoint(row.getLabel(), BigDecimal.valueOf(row.getValue())))
                .toList();

        List<AdminOverviewView.ChartPoint> divisionPoints = divisionDemandCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new AdminOverviewView.ChartPoint(e.getKey(), BigDecimal.valueOf(e.getValue())))
                .toList();

        Map<UUID, String> providerNames = providerCompletedCounts.isEmpty() ? Map.of() :
                users.findAllById(providerCompletedCounts.keySet()).stream()
                        .collect(Collectors.toMap(UserAccount::getId, UserAccount::getFullName, (a, b) -> a));
        List<AdminOverviewView.ChartPoint> providerPerformancePoints = providerCompletedCounts.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .limit(8)
                .map(e -> new AdminOverviewView.ChartPoint(
                        providerNames.getOrDefault(e.getKey(), "Provider"),
                        BigDecimal.valueOf(e.getValue())))
                .toList();

        Map<Integer, Long> ratingCounts = new HashMap<>();
        for (CustomerReview review : publishedReviews) {
            ratingCounts.merge(review.getRating(), 1L, Long::sum);
        }
        List<AdminOverviewView.ChartPoint> satisfactionPoints = publishedReviews.isEmpty() ? List.of() :
                List.of(5, 4, 3, 2, 1).stream()
                        .map(star -> new AdminOverviewView.ChartPoint(
                                star + " Star", BigDecimal.valueOf(ratingCounts.getOrDefault(star, 0L))))
                        .toList();

        List<AdminOverviewView.ChartPoint> paymentMethodPoints = paymentMethodCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new AdminOverviewView.ChartPoint(e.getKey(), BigDecimal.valueOf(e.getValue())))
                .toList();

        var charts = new AdminOverviewView.ChartMetrics(
                monthlyBookingsChart,
                monthlyRevenueChart,
                registrationPoints,
                categoryPoints,
                divisionPoints,
                providerPerformancePoints,
                satisfactionPoints,
                paymentMethodPoints);

        return new AdminOverviewView(userMetrics, bookingMetrics, financialMetrics, platformMetrics, charts);
    }

    private String resolveDivisionName(UUID locationId, Map<UUID, LocationNode> byId) {
        if (locationId == null) return null;
        LocationNode cursor = byId.get(locationId);
        Set<UUID> visited = new HashSet<>();
        while (cursor != null && visited.add(cursor.getId())) {
            if (cursor.getLevel() == LocationLevel.DIVISION) return cursor.getName();
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return null;
    }

    private <T> List<T> projectedFind(Class<T> type, String... fields) {
        Query query = new Query();
        for (String field : fields) {
            query.fields().include(field);
        }
        return mongo.find(query, type);
    }

    private <T> CompletableFuture<T> overviewQuery(Supplier<T> query) {
        return CompletableFuture.supplyAsync(query, overviewQueryExecutor);
    }

    private static long count(Map<String, Long> counts, Role role, AccountStatus status) {
        return counts.getOrDefault(role.name() + ":" + status.name(), 0L);
    }

    public Page<AdminUserView> users(String search, Role role, AccountStatus status, Pageable pageable) {
        return users.search(search, role, status, pageable).map(this::toView);
    }

    public AdminUserView user(UUID userId) {
        return users.findById(userId).map(this::toView)
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    public Page<AdminAuditView> userHistory(UUID userId, Pageable pageable) {
        if (!users.existsById(userId)) throw new NotFoundException("User not found.");
        return audits.findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc("USER", userId.toString(), pageable)
                .map(this::toView);
    }

    public AdminUserCredentialResult createUser(UUID actorId, CreateAdminUserRequest request, String remoteAddress) {
        String fullName = request.fullName().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phone = (request.phone() == null || request.phone().isBlank()) ? null : request.phone().trim();
        Role role = request.role() == null ? Role.ADMIN : request.role();

        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        if (phone != null && users.existsByPhone(phone)) {
            throw new ConflictException("An account with this phone number already exists.");
        }

        String temporaryPassword = generateTemporaryPassword();
        UserAccount account = new UserAccount(fullName, email, phone, passwordEncoder.encode(temporaryPassword), role);
        account.setStatus(AccountStatus.ACTIVE);
        account.setEmailVerified(true);
        UserAccount saved = users.save(account);

        audits.save(new AdminAuditRecord(actorId, "USER_CREATED", "USER", saved.getId().toString(),
                null, role.name() + " account created for " + email, remoteAddress));

        String roleTitle = readableRole(role);
        String emailBody = "Hello " + fullName + ",\n\n"
                + "Your BashaBondhu " + roleTitle + " account has been created by an administrator.\n\n"
                + "Login details:\n"
                + "Name: " + fullName + "\n"
                + "Email: " + email + "\n"
                + "Temporary Password: " + temporaryPassword + "\n"
                + "Role: " + roleTitle + "\n\n"
                + "Please sign in and change your password after your first login.\n\n"
                + "— BashaBondhu Team";

        boolean emailSent = mailSender.sendMail(email, "Your BashaBondhu " + roleTitle + " Account Credentials", emailBody);
        String message = emailSent
                ? "Account created. Login details were sent to " + email + "."
                : "Account created, but the email relay could not send the message. Copy the temporary password below and redeploy apps-script-otp.gs.";
        return new AdminUserCredentialResult(toView(saved), emailSent, message, emailSent ? null : temporaryPassword);
    }

    public AdminUserCredentialResult resetUserPassword(UUID actorId, UUID userId, String reason, String remoteAddress) {
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (target.getStatus() == AccountStatus.DELETED) {
            throw new ConflictException("Cannot reset password for a deleted account.");
        }
        String trimmedReason = (reason == null || reason.isBlank()) ? "Password reset by administrator" : reason.trim();
        String temporaryPassword = generateTemporaryPassword();
        target.updatePasswordHash(passwordEncoder.encode(temporaryPassword));
        UserAccount saved = users.save(target);
        authorityCache.evict(userId);

        audits.save(new AdminAuditRecord(actorId, "USER_PASSWORD_RESET", "USER", userId.toString(),
                "***", "Temporary password issued: " + trimmedReason, remoteAddress));

        String emailBody = "Hello " + saved.getFullName() + ",\n\n"
                + "An administrator has reset the password for your BashaBondhu account.\n\n"
                + "Email: " + saved.getEmail() + "\n"
                + "New Temporary Password: " + temporaryPassword + "\n\n"
                + "All previous sessions have been signed out. Please sign in and change this password right away.\n\n"
                + "— BashaBondhu Team";

        boolean emailSent = mailSender.sendMail(saved.getEmail(), "Your BashaBondhu Password Has Been Reset", emailBody);
        String message = emailSent
                ? "Password reset. A new temporary password was sent to " + saved.getEmail() + "."
                : "Password reset, but the email relay could not send the message. Copy the temporary password below.";
        return new AdminUserCredentialResult(toView(saved), emailSent, message, emailSent ? null : temporaryPassword);
    }

    public AdminUserView blockUser(UUID actorId, UUID userId, String reason, String remoteAddress) {
        if (actorId.equals(userId)) throw new ConflictException("You cannot block your own account.");
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (target.getStatus() == AccountStatus.DELETED) throw new ConflictException("Deleted accounts cannot be blocked.");
        if (target.getRole() == Role.ADMIN && target.getStatus() == AccountStatus.ACTIVE
                && users.countByRoleAndStatus(Role.ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw new ConflictException("Cannot block the last active administrator account.");
        }
        String trimmedReason = (reason == null || reason.isBlank()) ? "Blocked by administrator" : reason.trim();
        AccountStatus previous = target.getStatus();
        target.setStatus(AccountStatus.SUSPENDED);
        UserAccount saved = users.save(target);
        authorityCache.evict(userId);
        audits.save(new AdminAuditRecord(actorId, "USER_BLOCKED", "USER", userId.toString(),
                previous.name(), "SUSPENDED: " + trimmedReason, remoteAddress));
        return toView(saved);
    }

    public AdminUserView unblockUser(UUID actorId, UUID userId, String reason, String remoteAddress) {
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (target.getStatus() == AccountStatus.DELETED) throw new ConflictException("Deleted accounts cannot be reactivated.");
        String trimmedReason = (reason == null || reason.isBlank()) ? "Unblocked by administrator" : reason.trim();
        AccountStatus previous = target.getStatus();
        target.setStatus(AccountStatus.ACTIVE);
        UserAccount saved = users.save(target);
        authorityCache.evict(userId);
        audits.save(new AdminAuditRecord(actorId, "USER_UNBLOCKED", "USER", userId.toString(),
                previous.name(), "ACTIVE: " + trimmedReason, remoteAddress));
        return toView(saved);
    }

    public AdminUserView deleteUser(UUID actorId, UUID userId, String reason, String remoteAddress) {
        if (actorId.equals(userId)) throw new ConflictException("You cannot delete your own account.");
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (target.getRole() == Role.ADMIN && target.getStatus() == AccountStatus.ACTIVE
                && users.countByRoleAndStatus(Role.ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw new ConflictException("Cannot delete the last active administrator account.");
        }
        String trimmedReason = (reason == null || reason.isBlank()) ? "Permanently deleted by administrator" : reason.trim();
        AdminUserView snapshot = toView(target);

        // Clean up attached role assignments & manager profile before removing the account document permanently.
        mongo.remove(Query.query(Criteria.where("user_id").is(userId)), UserAccessRole.class);
        mongo.remove(Query.query(Criteria.where("_id").is(userId)), ManagerProfile.class);
        users.delete(target);
        authorityCache.evict(userId);

        audits.save(new AdminAuditRecord(actorId, "USER_PERMANENTLY_DELETED", "USER", userId.toString(),
                snapshot.role().name() + "/" + snapshot.status().name() + " (" + snapshot.email() + ")",
                "PERMANENTLY_DELETED: " + trimmedReason, remoteAddress));
        return snapshot;
    }

    public AdminUserView changeStatus(UUID actorId, UUID userId, ChangeAccountStatusRequest request, String remoteAddress) {
        if (actorId.equals(userId)) throw new ConflictException("You cannot change your own account status.");
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (request.status() == AccountStatus.DELETED) {
            return deleteUser(actorId, userId, request.reason(), remoteAddress);
        }
        if (target.getRole() == Role.ADMIN && target.getStatus() == AccountStatus.ACTIVE
                && request.status() != AccountStatus.ACTIVE
                && users.countByRoleAndStatus(Role.ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw new ConflictException("Cannot deactivate or suspend the last active administrator account.");
        }
        if (target.getStatus() == AccountStatus.DELETED) throw new ConflictException("Deleted accounts cannot be reactivated from this screen.");
        if (target.getStatus() == request.status()) return toView(target);

        AccountStatus previous = target.getStatus();
        target.setStatus(request.status());
        UserAccount saved = users.save(target);
        authorityCache.evict(userId);
        audits.save(new AdminAuditRecord(actorId, "USER_STATUS_CHANGED", "USER", userId.toString(),
                previous.name(), request.status().name() + ": " + request.reason().trim(), remoteAddress));
        return toView(saved);
    }

    public AdminUserView changeAccess(UUID actorId, UUID userId, ChangeAccountAccessRequest request, String remoteAddress) {
        if (actorId.equals(userId)) throw new ConflictException("You cannot change your own account access.");
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (request.status() == AccountStatus.DELETED) {
            return deleteUser(actorId, userId, request.reason(), remoteAddress);
        }
        if (target.getStatus() == AccountStatus.DELETED) {
            throw new ConflictException("Deleted accounts cannot be reactivated from this screen.");
        }
        boolean leavingActiveAdmin = target.getRole() == Role.ADMIN && target.getStatus() == AccountStatus.ACTIVE
                && (request.role() != Role.ADMIN || request.status() != AccountStatus.ACTIVE);
        if (leavingActiveAdmin && users.countByRoleAndStatus(Role.ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw new ConflictException("Cannot downgrade or block the last active administrator account.");
        }

        String reason = request.reason().trim();
        Role previousRole = target.getRole();
        AccountStatus previousStatus = target.getStatus();
        boolean roleChanged = previousRole != request.role();
        boolean statusChanged = previousStatus != request.status();
        if (!roleChanged && !statusChanged) return toView(target);

        if (roleChanged) {
            target.setRole(request.role());
            audits.save(new AdminAuditRecord(actorId, "USER_ROLE_CHANGED", "USER", userId.toString(),
                    previousRole.name(), request.role().name() + ": " + reason, remoteAddress));
        }
        if (statusChanged) {
            target.setStatus(request.status());
            audits.save(new AdminAuditRecord(actorId, "USER_STATUS_CHANGED", "USER", userId.toString(),
                    previousStatus.name(), request.status().name() + ": " + reason, remoteAddress));
        }
        UserAccount saved = users.save(target);
        authorityCache.evict(userId);
        return toView(saved);
    }

    private static String generateTemporaryPassword() {
        List<Character> chars = new ArrayList<>(16);
        chars.add(PWD_UPPER.charAt(SECURE_RANDOM.nextInt(PWD_UPPER.length())));
        chars.add(PWD_LOWER.charAt(SECURE_RANDOM.nextInt(PWD_LOWER.length())));
        chars.add(PWD_DIGITS.charAt(SECURE_RANDOM.nextInt(PWD_DIGITS.length())));
        chars.add(PWD_SYMBOLS.charAt(SECURE_RANDOM.nextInt(PWD_SYMBOLS.length())));
        for (int i = 4; i < 16; i++) {
            chars.add(PWD_ALL.charAt(SECURE_RANDOM.nextInt(PWD_ALL.length())));
        }
        Collections.shuffle(chars, SECURE_RANDOM);
        StringBuilder out = new StringBuilder(16);
        for (char c : chars) out.append(c);
        return out.toString();
    }

    private static String readableRole(Role role) {
        return switch (role) {
            case ADMIN -> "Admin";
            case SERVICE_MANAGER -> "Service Manager";
            case REGIONAL_OPERATOR -> "Regional Operator";
            case SUPPORT_AGENT -> "Support Agent";
            case PROVIDER -> "Provider";
            case CUSTOMER -> "Customer";
        };
    }

    public Page<AdminAuditView> auditLog(UUID actorId, String actorRole, String actionType, String entityType,
                                         String entityId, Instant from, Instant to, Pageable pageable) {
        return audits.search(actorId, actorRole, actionType, entityType, entityId, from, to, pageable)
                .map(this::toView);
    }

    private AdminUserView toView(UserAccount user) {
        return new AdminUserView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRole(), user.getStatus(), user.isEmailVerified(), user.getCreatedAt());
    }

    private AdminAuditView toView(AdminAuditRecord audit) {
        return new AdminAuditView(audit.getId(), audit.getActorId(), audit.getActorRole(), audit.getActionType(), audit.getEntityType(),
                audit.getEntityId(), audit.getPreviousValue(), audit.getNewValue(), audit.getRemoteAddress(),
                audit.getUserAgent(), audit.getOccurredAt());
    }
}
