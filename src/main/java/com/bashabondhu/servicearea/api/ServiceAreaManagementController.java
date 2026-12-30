package com.bashabondhu.servicearea.api;

import com.bashabondhu.servicearea.application.ServiceAreaManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.cache.annotation.CacheEvict;

@Validated
@RestController
@RequestMapping("/api/v1/admin/service-areas")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_AREA_MANAGE')")
public class ServiceAreaManagementController {
    private final ServiceAreaManagementService serviceAreas;

    public ServiceAreaManagementController(ServiceAreaManagementService serviceAreas) {
        this.serviceAreas = serviceAreas;
    }

    @GetMapping
    public ServiceAreaDashboardView list(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "ALL") String coverage,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return serviceAreas.page(q, coverage, page, size);
    }

    @GetMapping("/options")
    public ServiceAreaOptionsView options() {
        return serviceAreas.options();
    }

    @PutMapping("/{locationId}")
    @CacheEvict(cacheNames = {"public-locations", "public-location-path", "public-homepage-meta", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public ServiceAreaView configure(@AuthenticationPrincipal UUID actorId, @PathVariable UUID locationId,
            @Valid @RequestBody ServiceAreaCoverageRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        return serviceAreas.configure(actorId, locationId, request, httpRequest.getRemoteAddr());
    }

    @GetMapping("/{locationId}/providers")
    public Page<ProviderAreaAvailabilityView> providers(@PathVariable UUID locationId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return serviceAreas.providers(locationId, q, PageRequest.of(page, size,
                Sort.by(Sort.Order.asc("fullName"), Sort.Order.asc("id"))));
    }

    @PatchMapping("/{locationId}/providers/{providerId}")
    @CacheEvict(cacheNames = {"public-locations", "public-location-path", "public-homepage-meta", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public ProviderAreaAvailabilityView setProviderAvailability(@AuthenticationPrincipal UUID actorId,
            @PathVariable UUID locationId, @PathVariable UUID providerId,
            @Valid @RequestBody ProviderAvailabilityRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return serviceAreas.setProviderAvailability(actorId, locationId, providerId, request,
                httpRequest.getRemoteAddr());
    }
}
