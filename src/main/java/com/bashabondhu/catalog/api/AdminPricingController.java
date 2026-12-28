package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.application.PricingManagementService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.cache.annotation.CacheEvict;

@Validated
@RestController
@RequestMapping("/api/v1/admin/pricing")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_PRICE_UPDATE','PERM_SERVICE_VIEW')")
public class AdminPricingController {
    private final PricingManagementService pricing;

    public AdminPricingController(PricingManagementService pricing) { this.pricing = pricing; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_VIEW')")
    public Page<PricingServiceView> overview(@RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return pricing.overview(q, active, PageRequest.of(page, size, Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))));
    }

    @GetMapping("/{serviceId}/history")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PRICE_UPDATE')")
    public Page<PricingVersionView> history(@PathVariable UUID serviceId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return pricing.history(serviceId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "effectiveFrom")));
    }

    @PostMapping("/{serviceId}/versions")
    @CacheEvict(cacheNames = {"admin-service-list", "public-service-catalog", "public-service-details"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PRICE_UPDATE')")
    public PricingVersionView createVersion(@AuthenticationPrincipal UUID actorId, @PathVariable UUID serviceId,
            @Valid @RequestBody ServicePricingRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        return pricing.createVersion(actorId, serviceId, request, httpRequest.getRemoteAddr());
    }
}
