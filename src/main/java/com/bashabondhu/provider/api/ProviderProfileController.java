package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.PublicProviderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/provider/profile")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderProfileController {
    private final PublicProviderService providers;

    public ProviderProfileController(PublicProviderService providers) {
        this.providers = providers;
    }

    @GetMapping
    public ProviderPublicProfileView mine(@AuthenticationPrincipal UUID providerId) {
        return providers.ownProfile(providerId);
    }

    @PutMapping
    @CacheEvict(cacheNames = {"public-featured-providers", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public ProviderPublicProfileView update(@AuthenticationPrincipal UUID providerId,
                                            @Valid @RequestBody UpdateProviderProfileRequest request) {
        return providers.updateOwnProfile(providerId, request);
    }
}
