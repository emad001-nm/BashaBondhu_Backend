package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.PublicProviderService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/providers")
public class PublicProviderController {
    private final PublicProviderService providers;

    public PublicProviderController(PublicProviderService providers) {
        this.providers = providers;
    }

    @GetMapping("/featured")
    @Cacheable(cacheNames = "public-featured-providers", key = "(#locationId == null ? 'all' : #locationId.toString()) + ':' + #limit")
    public List<PublicProviderView> featured(@RequestParam(required = false) UUID locationId,
                                             @RequestParam(defaultValue = "8") @Min(1) @Max(24) int limit) {
        return providers.featured(locationId, limit);
    }

    @GetMapping("/search")
    @Cacheable(cacheNames = "public-provider-search")
    public Page<PublicProviderView> search(
            @RequestParam(required = false) @Size(max = 120) String q,
            @RequestParam(required = false) @Size(max = 120) String category,
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) @Size(max = 120) String skill,
            @RequestParam(required = false) @DecimalMin("0") Double minRating,
            @RequestParam(required = false) @Min(0) Integer minExperienceMonths,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @RequestParam(defaultValue = "true") boolean verifiedOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size) {
        return providers.search(q, category, locationId, skill, minRating, minExperienceMonths,
                availableOnly, verifiedOnly, PageRequest.of(page, size));
    }

    @GetMapping("/{id}/public")
    @Cacheable(cacheNames = "public-provider-card", key = "#id")
    public PublicProviderView publicProfile(@PathVariable UUID id) {
        return providers.publicProfile(id);
    }

    @GetMapping("/{id}/profile")
    @Cacheable(cacheNames = "public-provider-profile", key = "#id")
    public ProviderPublicProfileView fullPublicProfile(@PathVariable UUID id) {
        return providers.fullPublicProfile(id);
    }
}
