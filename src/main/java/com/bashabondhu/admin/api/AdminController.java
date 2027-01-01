package com.bashabondhu.admin.api;

import com.bashabondhu.admin.application.AdminAccountInsightsService;
import com.bashabondhu.admin.application.AdminService;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
import java.util.UUID;
import java.time.LocalDate;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.format.annotation.DateTimeFormat;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_USER_VIEW','PERM_USER_UPDATE','PERM_CUSTOMER_VIEW','PERM_AUDIT_VIEW','PERM_REPORT_VIEW')")
public class AdminController {
    private final AdminService admin;
    private final AdminAccountInsightsService insights;

    public AdminController(AdminService admin, AdminAccountInsightsService insights) {
        this.admin = admin;
        this.insights = insights;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_REPORT_VIEW')")
    public AdminOverviewView overview() { return admin.overview(); }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_USER_VIEW') or (#role == T(com.bashabondhu.auth.domain.Role).CUSTOMER and hasAuthority('PERM_CUSTOMER_VIEW'))")
    public Page<AdminUserView> users(@RequestParam(required = false) String q,
                                     @RequestParam(required = false) Role role,
                                     @RequestParam(required = false) AccountStatus status,
                                     @RequestParam(defaultValue = "0") @Min(0) int page,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return admin.users(q, role, status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_USER_VIEW')")
    public AdminUserView user(@PathVariable UUID id) { return admin.user(id); }

    @GetMapping("/users/{id}/history")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_AUDIT_VIEW')")
    public Page<AdminAuditView> userHistory(@PathVariable UUID id,
                                            @RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return admin.userHistory(id, PageRequest.of(page, size));
    }

    @GetMapping("/users/{id}/insights")
    @PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_USER_VIEW','PERM_CUSTOMER_VIEW')")
    public AdminAccountInsightsView userInsights(@PathVariable UUID id) { return insights.forUser(id); }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(cacheNames = {"admin-overview", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserCredentialResult createUser(@AuthenticationPrincipal UUID actorId,
                                                @Valid @RequestBody CreateAdminUserRequest request,
                                                jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.createUser(actorId, request, httpRequest.getRemoteAddr());
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserCredentialResult resetUserPassword(@AuthenticationPrincipal UUID actorId,
                                                       @PathVariable UUID id,
                                                       @Valid @RequestBody AdminActionReasonRequest request,
                                                       jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.resetUserPassword(actorId, id, request.reason(), httpRequest.getRemoteAddr());
    }

    @PostMapping("/users/{id}/block")
    @CacheEvict(cacheNames = {"admin-overview", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserView blockUser(@AuthenticationPrincipal UUID actorId,
                                   @PathVariable UUID id,
                                   @Valid @RequestBody AdminActionReasonRequest request,
                                   jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.blockUser(actorId, id, request.reason(), httpRequest.getRemoteAddr());
    }

    @PostMapping("/users/{id}/unblock")
    @CacheEvict(cacheNames = {"admin-overview", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserView unblockUser(@AuthenticationPrincipal UUID actorId,
                                     @PathVariable UUID id,
                                     @Valid @RequestBody AdminActionReasonRequest request,
                                     jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.unblockUser(actorId, id, request.reason(), httpRequest.getRemoteAddr());
    }

    @DeleteMapping("/users/{id}")
    @CacheEvict(cacheNames = {"admin-overview", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserView deleteUser(@AuthenticationPrincipal UUID actorId,
                                    @PathVariable UUID id,
                                    @RequestParam(required = false) String reason,
                                    jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.deleteUser(actorId, id, reason, httpRequest.getRemoteAddr());
    }

    @PatchMapping("/users/{id}/status")
    @CacheEvict(cacheNames = {"admin-overview", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_USER_UPDATE')")
    public AdminUserView changeStatus(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                                      @Valid @RequestBody ChangeAccountStatusRequest request,
                                      jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.changeStatus(actorId, id, request, httpRequest.getRemoteAddr());
    }

    @PatchMapping("/users/{id}/access")
    @CacheEvict(cacheNames = {"admin-overview", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_USER_UPDATE')")
    public AdminUserView changeAccess(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                                      @Valid @RequestBody ChangeAccountAccessRequest request,
                                      jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.changeAccess(actorId, id, request, httpRequest.getRemoteAddr());
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_AUDIT_VIEW')")
    public Page<AdminAuditView> auditLogs(@RequestParam(required = false) UUID actorId,
                                          @RequestParam(required = false) String actorRole,
                                          @RequestParam(required = false) String actionType,
                                          @RequestParam(required = false) String entityType,
                                          @RequestParam(required = false) String entityId,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                                          @RequestParam(defaultValue = "0") @Min(0) int page,
                                          @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        Instant from = fromDate == null ? null : fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = toDate == null ? null : toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return admin.auditLog(actorId, actorRole, actionType, entityType, entityId, from, to,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")));
    }
}
