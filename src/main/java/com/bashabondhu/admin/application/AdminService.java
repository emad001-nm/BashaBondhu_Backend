package com.bashabondhu.admin.application;

import com.bashabondhu.admin.api.*;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.security.AuthAuthorityCache;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

@Service
public class AdminService {
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final ServiceOfferingRepository services;
    private final ServiceCategoryRepository categories;
    private final BookingRepository bookings;
    private final Executor overviewQueryExecutor;
    private final AuthAuthorityCache authorityCache;

    public AdminService(UserAccountRepository users, AdminAuditRepository audits, ServiceOfferingRepository services,
                        ServiceCategoryRepository categories, BookingRepository bookings,
                        @Qualifier("adminOverviewQueryExecutor") Executor overviewQueryExecutor,
                        AuthAuthorityCache authorityCache) {
        this.users = users;
        this.audits = audits;
        this.services = services;
        this.categories = categories;
        this.bookings = bookings;
        this.overviewQueryExecutor = overviewQueryExecutor;
        this.authorityCache = authorityCache;
    }

    @Cacheable(cacheNames = "admin-overview")
    public AdminOverviewView overview() {
        // These independent aggregate queries previously ran one after another
        // against a remote production database. Parallel reads reduce the request
        // to roughly one database round trip while remaining within the Hikari pool.
        var roleStatusFuture = overviewQuery(users::roleStatusCounts);
        var registrationFuture = overviewQuery(() -> users.registrationTrend(YearMonth.now(ZoneOffset.UTC)
                .minusMonths(11).atDay(1).atStartOfDay()));
        var categoryPopularityFuture = overviewQuery(services::categoryPopularity);
        var activeCategoriesFuture = overviewQuery(categories::countByActiveTrue);
        var activeServicesFuture = overviewQuery(services::countByActiveTrue);
        var bookingStatusFuture = overviewQuery(bookings::statusCounts);

        Map<Role, Long> roleCounts = new HashMap<>();
        Map<AccountStatus, Long> accountStatusCounts = new HashMap<>();
        Map<String, Long> roleStatusCounts = new HashMap<>();
        for (var row : roleStatusFuture.join()) {
            roleCounts.merge(row.getRole(), row.getTotal(), Long::sum);
            accountStatusCounts.merge(row.getStatus(), row.getTotal(), Long::sum);
            roleStatusCounts.put(row.getRole().name() + ":" + row.getStatus().name(), row.getTotal());
        }
        var metrics = new AdminOverviewView.UserMetrics(
                roleCounts.getOrDefault(Role.CUSTOMER, 0L), roleCounts.getOrDefault(Role.PROVIDER, 0L),
                count(roleStatusCounts, Role.PROVIDER, AccountStatus.ACTIVE),
                count(roleStatusCounts, Role.PROVIDER, AccountStatus.PENDING_VERIFICATION),
                count(roleStatusCounts, Role.PROVIDER, AccountStatus.SUSPENDED),
                roleCounts.getOrDefault(Role.SERVICE_MANAGER, 0L), roleCounts.getOrDefault(Role.REGIONAL_OPERATOR, 0L),
                roleCounts.getOrDefault(Role.SUPPORT_AGENT, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.ACTIVE, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.INACTIVE, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.SUSPENDED, 0L),
                accountStatusCounts.getOrDefault(AccountStatus.PENDING_VERIFICATION, 0L));
        Map<String, Long> registrations = new HashMap<>();
        registrationFuture.join().forEach(row -> {
            int yearMonth = row.getYearMonth().intValue();
            registrations.put(YearMonth.of(yearMonth / 100, yearMonth % 100).toString(), row.getCountValue());
        });
        List<AdminOverviewView.ChartPoint> registrationPoints = new ArrayList<>();
        DateTimeFormatter monthLabel = DateTimeFormatter.ofPattern("MMM yy");
        for (int offset = 11; offset >= 0; offset--) {
            YearMonth month = YearMonth.now(ZoneOffset.UTC).minusMonths(offset);
            registrationPoints.add(new AdminOverviewView.ChartPoint(month.format(monthLabel),
                    BigDecimal.valueOf(registrations.getOrDefault(month.toString(), 0L))));
        }
        List<AdminOverviewView.ChartPoint> categoryPoints = categoryPopularityFuture.join().stream()
                .map(row -> new AdminOverviewView.ChartPoint(row.getLabel(), BigDecimal.valueOf(row.getValue())))
                .toList();
        var charts = new AdminOverviewView.ChartMetrics(List.of(), List.of(), registrationPoints, categoryPoints,
                List.of(), List.of(), List.of(), List.of());
        var platform = new AdminOverviewView.PlatformMetrics(activeCategoriesFuture.join(), activeServicesFuture.join(),
                null, null, null, null);
        Map<BookingStatus, Long> bookingCounts = new HashMap<>();
        long bookingTotal = 0;
        for (var row : bookingStatusFuture.join()) {
            bookingCounts.put(row.getStatus(), row.getTotal());
            bookingTotal += row.getTotal();
        }
        var bookingMetrics = new AdminOverviewView.BookingMetrics(bookingTotal,
                bookingCounts.getOrDefault(BookingStatus.PENDING, 0L),
                bookingCounts.getOrDefault(BookingStatus.CONFIRMED, 0L),
                bookingCounts.getOrDefault(BookingStatus.ACTIVE, 0L),
                bookingCounts.getOrDefault(BookingStatus.COMPLETED, 0L),
                bookingCounts.getOrDefault(BookingStatus.CANCELLED, 0L),
                bookingCounts.getOrDefault(BookingStatus.DISPUTED, 0L));
        return new AdminOverviewView(metrics,
                bookingMetrics,
                new AdminOverviewView.FinancialMetrics(null, null, null, null, null, null, null),
                platform, charts);
    }

    private <T> CompletableFuture<T> overviewQuery(Supplier<T> query) {
        return CompletableFuture.supplyAsync(query, overviewQueryExecutor);
    }

    private static long count(Map<String, Long> counts, Role role, AccountStatus status) {
        return counts.getOrDefault(role.name() + ":" + status.name(), 0L);
    }

    @Transactional(readOnly = true)
    public Page<AdminUserView> users(String search, Role role, AccountStatus status, Pageable pageable) {
        Specification<UserAccount> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) predicates.add(builder.equal(root.get("role"), role));
            if (status != null) predicates.add(builder.equal(root.get("status"), status));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                List<Predicate> matches = new ArrayList<>(List.of(
                        builder.like(builder.lower(root.get("fullName")), pattern),
                        builder.like(builder.lower(root.get("email")), pattern),
                        builder.like(builder.lower(root.get("phone")), pattern)));
                try { matches.add(builder.equal(root.get("id"), UUID.fromString(search.trim()))); }
                catch (IllegalArgumentException ignored) { /* Name/email/phone search remains available. */ }
                predicates.add(builder.or(matches.toArray(Predicate[]::new)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return users.findAll(specification, pageable).map(this::toView);
    }

    @Transactional(readOnly = true)
    public AdminUserView user(UUID userId) {
        return users.findById(userId).map(this::toView)
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public Page<AdminAuditView> userHistory(UUID userId, Pageable pageable) {
        if (!users.existsById(userId)) throw new NotFoundException("User not found.");
        return audits.findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc("USER", userId.toString(), pageable)
                .map(this::toView);
    }

    @Transactional
    public AdminUserView changeStatus(UUID actorId, UUID userId, ChangeAccountStatusRequest request, String remoteAddress) {
        if (actorId.equals(userId)) throw new ConflictException("You cannot change your own account status.");
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (request.status() == AccountStatus.DELETED) {
            throw new ConflictException("Account deletion requires a retention-policy workflow and is not available here.");
        }
        if (target.getRole() == Role.ADMIN) throw new ConflictException("Administrator accounts require a separate protected recovery process.");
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

    @Transactional
    public AdminUserView changeAccess(UUID actorId, UUID userId, ChangeAccountAccessRequest request, String remoteAddress) {
        if (actorId.equals(userId)) throw new ConflictException("You cannot change your own account access.");
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        if (target.getRole() == Role.ADMIN || request.role() == Role.ADMIN) {
            throw new ConflictException("Administrator role changes require a separate protected workflow.");
        }
        if (request.status() == AccountStatus.DELETED) {
            throw new ConflictException("Account deletion requires a retention-policy workflow and is not available here.");
        }
        if (target.getStatus() == AccountStatus.DELETED) {
            throw new ConflictException("Deleted accounts cannot be reactivated from this screen.");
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

    @Transactional(readOnly = true)
    public Page<AdminAuditView> auditLog(UUID actorId, String actorRole, String actionType, String entityType,
                                         String entityId, Instant from, Instant to, Pageable pageable) {
        Specification<AdminAuditRecord> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (actorId != null) predicates.add(builder.equal(root.get("actorId"), actorId));
            if (actorRole != null && !actorRole.isBlank()) predicates.add(builder.equal(
                    builder.lower(root.get("actorRole")), actorRole.trim().toLowerCase()));
            if (actionType != null && !actionType.isBlank()) predicates.add(builder.like(
                    builder.lower(root.get("actionType")), "%" + actionType.trim().toLowerCase() + "%"));
            if (entityType != null && !entityType.isBlank()) predicates.add(builder.equal(
                    builder.lower(root.get("entityType")), entityType.trim().toLowerCase()));
            if (entityId != null && !entityId.isBlank()) predicates.add(builder.like(
                    builder.lower(root.get("entityId")), "%" + entityId.trim().toLowerCase() + "%"));
            if (from != null) predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), from));
            if (to != null) predicates.add(builder.lessThan(root.get("occurredAt"), to));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return audits.findAll(specification, pageable).map(this::toView);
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
