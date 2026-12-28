package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.application.ServiceManagementService;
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

@Validated
@RestController
@RequestMapping("/api/v1/admin/services")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_SERVICE_VIEW','PERM_SERVICE_CREATE','PERM_SERVICE_UPDATE')")
public class AdminServiceController {
    private final ServiceManagementService services;
    public AdminServiceController(ServiceManagementService services) { this.services = services; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_VIEW')")
    public Page<ManagedServiceView> list(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) Boolean active,
                                 @RequestParam(defaultValue = "0") @Min(0) int page,
                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return services.list(q, category, active, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name")));
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(cacheNames = {"admin-overview", "admin-service-list", "public-service-catalog", "public-service-details", "public-homepage-meta", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_CREATE')")
    public ManagedServiceView create(@AuthenticationPrincipal UUID actorId, @Valid @RequestBody ServiceOfferingRequest request,
                              jakarta.servlet.http.HttpServletRequest http) {
        return services.create(actorId, request, http.getRemoteAddr());
    }

    @PutMapping("/{id}")
    @CacheEvict(cacheNames = {"admin-overview", "admin-service-list", "public-service-catalog", "public-service-details", "public-homepage-meta", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_UPDATE')")
    public ManagedServiceView update(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                              @Valid @RequestBody ServiceOfferingRequest request,
                              jakarta.servlet.http.HttpServletRequest http) {
        return services.update(actorId, id, request, http.getRemoteAddr());
    }

    @PatchMapping("/{id}/status")
    @CacheEvict(cacheNames = {"admin-overview", "admin-service-list", "public-service-catalog", "public-service-details", "public-homepage-meta", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_UPDATE')")
    public ManagedServiceView status(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                              @Valid @RequestBody ServiceStatusRequest request,
                              jakarta.servlet.http.HttpServletRequest http) {
        return services.changeStatus(actorId, id, request, http.getRemoteAddr());
    }
}
