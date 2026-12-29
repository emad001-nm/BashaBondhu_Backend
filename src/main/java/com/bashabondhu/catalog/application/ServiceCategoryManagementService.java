package com.bashabondhu.catalog.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.catalog.api.ServiceCategoryRequest;
import com.bashabondhu.catalog.api.ServiceCategoryView;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ServiceCategoryManagementService {
    private final ServiceCategoryRepository categories;
    private final AdminAuditRepository audits;
    private final CatalogImageStorage images;

    public ServiceCategoryManagementService(ServiceCategoryRepository categories, AdminAuditRepository audits,
                                            CatalogImageStorage images) {
        this.categories = categories; this.audits = audits; this.images = images;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "admin-service-categories", key = "#activeOnly")
    public List<ServiceCategoryView> list(boolean activeOnly) {
        List<ServiceCategory> rows = activeOnly ? categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc()
                : categories.findAllByOrderByParentIdAscDisplayOrderAscNameAsc();
        Set<UUID> activeParents = activeOnly ? rows.stream().filter(c -> c.getParentId() == null)
                .map(ServiceCategory::getId).collect(java.util.stream.Collectors.toSet()) : Set.of();
        return rows.stream().filter(c -> !activeOnly || c.getParentId() == null || activeParents.contains(c.getParentId()))
                .map(this::view).toList();
    }

    @Transactional
    public ServiceCategoryView create(UUID actorId, ServiceCategoryRequest request, String remoteAddress) {
        validateParent(request.parentId());
        ensureSlugAvailable(request.slug(), null);
        ServiceCategory category = categories.save(new ServiceCategory(request.parentId(), request.name(), request.slug(),
                request.description(), request.imageUrl(), request.iconKey(), request.displayOrder(), false));
        audit(actorId, "SERVICE_CATEGORY_CREATED", category, null, describe(category), remoteAddress);
        return view(category);
    }

    @Transactional
    public ServiceCategoryView update(UUID actorId, UUID id, ServiceCategoryRequest request, String remoteAddress) {
        ServiceCategory category = requireCategory(id);
        if (!java.util.Objects.equals(category.getParentId(), request.parentId()))
            throw new ConflictException("Category parent cannot be changed after creation. Create a new category under the correct parent.");
        ensureSlugAvailable(request.slug(), id);
        String before = describe(category);
        category.updateDetails(request.name(), request.slug(), request.description(), request.imageUrl(),
                request.iconKey(), request.displayOrder());
        category = categories.save(category);
        audit(actorId, "SERVICE_CATEGORY_UPDATED", category, before, describe(category), remoteAddress);
        return view(category);
    }

    @Transactional
    public ServiceCategoryView changeStatus(UUID actorId, UUID id, boolean active, String reason, String remoteAddress) {
        ServiceCategory category = requireCategory(id);
        if (!active && categories.existsByParentIdAndActiveTrue(id))
            throw new ConflictException("Deactivate active subcategories before deactivating this category.");
        if (category.isActive() != active) {
            boolean previous = category.isActive();
            category.setActive(active);
            category = categories.save(category);
            audit(actorId, active ? "SERVICE_CATEGORY_ACTIVATED" : "SERVICE_CATEGORY_DEACTIVATED", category,
                    Boolean.toString(previous), active + ": " + reason.trim(), remoteAddress);
        }
        return view(category);
    }

    @Transactional(readOnly = true)
    public List<ServiceCategoryView> subcategories(UUID parentId, boolean activeOnly) {
        ServiceCategory parent = requireCategory(parentId);
        if (parent.getParentId() != null) throw new ConflictException("Subcategories can only be listed beneath a main category.");
        return (activeOnly ? categories.findByParentIdAndActiveTrueOrderByDisplayOrderAscNameAsc(parentId)
                : categories.findByParentIdOrderByDisplayOrderAscNameAsc(parentId)).stream().map(this::view).toList();
    }

    public String uploadImage(UUID actorId, byte[] bytes, String contentType, String originalFilename, String remoteAddress) {
        if (bytes.length == 0 || bytes.length > 5 * 1024 * 1024)
            throw new ConflictException("Category images must be between 1 byte and 5 MB.");
        String extension = imageExtension(contentType, bytes);
        String imageUrl = images.upload(bytes, contentType, extension);
        audits.save(new AdminAuditRecord(actorId, "SERVICE_CATEGORY_IMAGE_UPLOADED", "SERVICE_CATEGORY_IMAGE",
                UUID.randomUUID().toString(), null, originalFilename, remoteAddress));
        return imageUrl;
    }

    @Transactional(readOnly = true)
    public void requireActiveSlug(String slug) {
        if (!categories.existsBySlugIgnoreCaseAndActiveTrue(slug.trim()))
            throw new ConflictException("Select an active service category.");
    }

    private String imageExtension(String contentType, byte[] bytes) {
        if ("image/png".equals(contentType) && bytes.length >= 8 && (bytes[0] & 255) == 137
                && bytes[1] == 80 && bytes[2] == 78 && bytes[3] == 71) return "png";
        if ("image/jpeg".equals(contentType) && bytes.length >= 3 && (bytes[0] & 255) == 255
                && (bytes[1] & 255) == 216 && (bytes[2] & 255) == 255) return "jpg";
        if ("image/webp".equals(contentType) && bytes.length >= 12 && new String(bytes, 0, 4).equals("RIFF")
                && new String(bytes, 8, 4).equals("WEBP")) return "webp";
        throw new ConflictException("Upload a valid PNG, JPEG or WebP image.");
    }

    private void validateParent(UUID parentId) {
        if (parentId == null) return;
        ServiceCategory parent = requireCategory(parentId);
        if (parent.getParentId() != null) throw new ConflictException("Only main categories can contain subcategories.");
        if (!parent.isActive()) throw new ConflictException("Subcategories require an active main category.");
    }
    private void ensureSlugAvailable(String slug, UUID exceptId) {
        boolean exists = exceptId == null ? categories.existsBySlugIgnoreCase(slug.trim())
                : categories.existsBySlugIgnoreCaseAndIdNot(slug.trim(), exceptId);
        if (exists) throw new ConflictException("A category already uses this slug.");
    }
    private ServiceCategory requireCategory(UUID id) { return categories.findById(id).orElseThrow(() -> new NotFoundException("Service category not found.")); }
    private void audit(UUID actorId, String action, ServiceCategory category, String previous, String next, String remoteAddress) {
        audits.save(new AdminAuditRecord(actorId, action, "SERVICE_CATEGORY", category.getId().toString(), previous, next, remoteAddress));
    }
    private String describe(ServiceCategory category) {
        return category.getName()+" ("+category.getSlug()+"); parent="+category.getParentId()+"; order="+
                category.getDisplayOrder()+"; active="+category.isActive()+"; image="+category.getImageUrl()+"; icon="+category.getIconKey();
    }
    private ServiceCategoryView view(ServiceCategory category) {
        return new ServiceCategoryView(category.getId(), category.getParentId(), category.getName(), category.getSlug(),
                category.getDescription(), category.getImageUrl(), category.getIconKey(), category.getDisplayOrder(),
                category.isActive(), category.getCreatedAt(), category.getUpdatedAt());
    }
}
