package com.bashabondhu.servicearea.api;

import com.bashabondhu.servicearea.application.ProviderServiceAreaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;

@RestController
@RequestMapping("/api/v1/provider/service-areas")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderServiceAreaController {
    private final ProviderServiceAreaService serviceAreas;
    public ProviderServiceAreaController(ProviderServiceAreaService serviceAreas) { this.serviceAreas = serviceAreas; }
    @GetMapping public List<ProviderServiceAreaView> mine(@AuthenticationPrincipal UUID providerId) { return serviceAreas.mine(providerId); }
    @PutMapping
    @CacheEvict(cacheNames = {"public-locations", "public-location-path", "public-homepage-meta", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public List<ProviderServiceAreaView> update(@AuthenticationPrincipal UUID providerId,
            @Valid @RequestBody ProviderServiceAreasRequest request, HttpServletRequest http) {
        return serviceAreas.update(providerId, request, http.getRemoteAddr());
    }
}
