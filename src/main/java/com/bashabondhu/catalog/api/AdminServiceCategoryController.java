package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.application.ServiceCategoryManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/service-categories")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_SERVICE_VIEW','PERM_SERVICE_CREATE','PERM_SERVICE_UPDATE')")
public class AdminServiceCategoryController {
    private final ServiceCategoryManagementService categories;
    public AdminServiceCategoryController(ServiceCategoryManagementService categories) { this.categories = categories; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_VIEW')")
    public List<ServiceCategoryView> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return categories.list(activeOnly);
    }

    @GetMapping("/{parentId}/subcategories")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_VIEW')")
    public List<ServiceCategoryView> subcategories(@PathVariable UUID parentId,
                                                    @RequestParam(defaultValue = "false") boolean activeOnly) {
        return categories.subcategories(parentId, activeOnly);
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(cacheNames = {"admin-overview", "admin-service-categories", "public-categories", "public-service-catalog", "public-service-details", "public-homepage-meta", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_CREATE')")
    public ServiceCategoryView create(@AuthenticationPrincipal UUID actorId,
            @Valid @RequestBody ServiceCategoryRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return categories.create(actorId, request, http.getRemoteAddr());
    }

    @PutMapping("/{id}")
    @CacheEvict(cacheNames = {"admin-overview", "admin-service-categories", "public-categories", "public-service-catalog", "public-service-details", "public-homepage-meta", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_UPDATE')")
    public ServiceCategoryView update(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            @Valid @RequestBody ServiceCategoryRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return categories.update(actorId, id, request, http.getRemoteAddr());
    }

    @PatchMapping("/{id}/status")
    @CacheEvict(cacheNames = {"admin-overview", "admin-service-categories", "public-categories", "public-service-catalog", "public-service-details", "public-homepage-meta", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_UPDATE')")
    public ServiceCategoryView status(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            @Valid @RequestBody CategoryStatusRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return categories.changeStatus(actorId, id, request.active(), request.reason(), http.getRemoteAddr());
    }

    @PostMapping(value = "/images", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SERVICE_UPDATE')")
    public CategoryImageUploadView uploadImage(@AuthenticationPrincipal UUID actorId,
            @RequestPart("file") MultipartFile file, jakarta.servlet.http.HttpServletRequest http) throws IOException {
        if (file.isEmpty() || file.getSize() > 5L * 1024 * 1024)
            throw new com.bashabondhu.common.exception.ConflictException("Category images must be between 1 byte and 5 MB.");
        String url = categories.uploadImage(actorId, file.getBytes(), file.getContentType(), file.getOriginalFilename(), http.getRemoteAddr());
        return new CategoryImageUploadView(url);
    }

    public record CategoryStatusRequest(boolean active, @NotBlank @Size(max = 500) String reason) {}
    public record CategoryImageUploadView(String imageUrl) {}
}
