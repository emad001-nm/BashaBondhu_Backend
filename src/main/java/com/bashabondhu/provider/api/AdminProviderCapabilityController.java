package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.ProviderCapabilityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;

@RestController
@RequestMapping("/api/v1/admin/provider-capabilities")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROVIDER_VERIFY')")
public class AdminProviderCapabilityController {
    private final ProviderCapabilityService capabilities;
    public AdminProviderCapabilityController(ProviderCapabilityService capabilities) { this.capabilities = capabilities; }
    @GetMapping("/pending") public List<ProviderCapabilityView> pending() { return capabilities.pending(); }
    @PatchMapping("/{id}")
    @CacheEvict(cacheNames = {"public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public ProviderCapabilityView decide(@AuthenticationPrincipal UUID actorId,
            @PathVariable UUID id, @Valid @RequestBody ProviderCapabilityDecisionRequest request, HttpServletRequest http) {
        return capabilities.decide(actorId, id, request, http.getRemoteAddr());
    }
}
