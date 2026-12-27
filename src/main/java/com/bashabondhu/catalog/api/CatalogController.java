package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.application.CatalogListingService;
import com.bashabondhu.catalog.application.CatalogService;
import com.bashabondhu.catalog.application.ServiceDetailsService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.Cacheable;
import java.math.BigDecimal;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/services")
public class CatalogController {
    private final CatalogService catalog;
    private final CatalogListingService listing;
    private final ServiceDetailsService details;

    public CatalogController(CatalogService catalog, CatalogListingService listing, ServiceDetailsService details) {
        this.catalog = catalog;
        this.listing = listing;
        this.details = details;
    }

    @GetMapping
    public Page<ServiceView> browse(@RequestParam(required = false) String category,
                                    @RequestParam(required = false) UUID locationId,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return catalog.browse(category, locationId, PageRequest.of(page, size, Sort.by("name").ascending()));
    }

    @GetMapping("/catalog")
    @Cacheable(cacheNames = "public-service-catalog", key = "T(java.util.Arrays).deepToString(#root.args)")
    public Page<CatalogListingView> catalogSearch(
            @RequestParam(required = false) @Size(max = 120) String q,
            @RequestParam(required = false) @Size(max = 120) String category,
            @RequestParam(required = false) @Size(max = 120) String subcategory,
            @RequestParam(required = false) UUID locationId,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @RequestParam(required = false) @DecimalMin("0") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin("0") BigDecimal maxPrice,
            @RequestParam(required = false) @DecimalMin("0") Double minRating,
            @RequestParam(defaultValue = "POPULARITY") CatalogSort sort,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "24") @Min(1) @Max(100) int size) {
        return listing.search(q, category, subcategory, locationId, availableOnly,
                minPrice, maxPrice, minRating, sort, PageRequest.of(page, size));
    }

    @GetMapping("/{id}/details")
    public ServiceDetailsView details(@PathVariable UUID id, @RequestParam(required = false) UUID locationId) {
        return details.getDetails(id, locationId);
    }

    @GetMapping("/{id}")
    public ServiceView get(@PathVariable UUID id, @RequestParam(required = false) UUID locationId) { return catalog.get(id, locationId); }
}
