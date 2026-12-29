package com.bashabondhu.provider.api;

import com.bashabondhu.admin.api.AdminAccountInsightsView;
import com.bashabondhu.admin.application.AdminAccountInsightsService;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.provider.application.ProviderManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/providers")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_PROVIDER_VIEW','PERM_PROVIDER_MANAGE','PERM_AUDIT_VIEW')")
public class ProviderAdminController {
    private final ProviderManagementService providers;
    private final AdminAccountInsightsService insights;

    public ProviderAdminController(ProviderManagementService providers, AdminAccountInsightsService insights) {
        this.providers = providers;
        this.insights = insights;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROVIDER_VIEW')")
    public Page<ProviderAccountView> list(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) AccountStatus status,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return providers.list(q, status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROVIDER_VIEW')")
    public ProviderAccountView profile(@PathVariable UUID id) { return providers.profile(id); }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_AUDIT_VIEW')")
    public Page<ProviderAuditView> history(@PathVariable UUID id,
                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return providers.history(id, PageRequest.of(page, size));
    }

    @GetMapping("/{id}/insights")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROVIDER_VIEW')")
    public AdminAccountInsightsView insights(@PathVariable UUID id) { return insights.forProvider(id); }

    @PatchMapping("/{id}/status")
    @CacheEvict(cacheNames = {"admin-overview", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROVIDER_MANAGE')")
    public ProviderAccountView changeStatus(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                                      @Valid @RequestBody ChangeProviderStatusRequest request,
                                      jakarta.servlet.http.HttpServletRequest httpRequest) {
        return providers.changeStatus(actorId, id, request, httpRequest.getRemoteAddr());
    }
}
