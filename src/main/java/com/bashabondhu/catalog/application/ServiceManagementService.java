package com.bashabondhu.catalog.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.catalog.api.ServiceOfferingRequest;
import com.bashabondhu.catalog.api.ServiceStatusRequest;
import com.bashabondhu.catalog.api.ServiceView;
import com.bashabondhu.catalog.api.ManagedServiceView;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.warranty.persistence.WarrantyPolicyRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import java.math.BigDecimal;

@Service
public class ServiceManagementService {
    private final ServiceOfferingRepository services;
    private final AdminAuditRepository audits;
    private final ServiceCategoryRepository categories;
    private final ServicePricingVersionRepository pricingVersions;
    private final WarrantyPolicyRepository warrantyPolicies;

    public ServiceManagementService(ServiceOfferingRepository services, AdminAuditRepository audits,
                                    ServiceCategoryRepository categories, ServicePricingVersionRepository pricingVersions,
                                    WarrantyPolicyRepository warrantyPolicies) {
        this.services = services;
        this.audits = audits;
        this.categories = categories;
        this.pricingVersions = pricingVersions;
        this.warrantyPolicies = warrantyPolicies;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "admin-service-list")
    public Page<ManagedServiceView> list(String query, String categorySlug, Boolean active, Pageable pageable) {
        Specification<ServiceOffering> filters = (root, criteria, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (categorySlug != null && !categorySlug.isBlank())
                predicates.add(builder.equal(builder.lower(root.get("categorySlug")), categorySlug.trim().toLowerCase()));
            if (active != null) predicates.add(builder.equal(root.get("active"), active));
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(builder.or(builder.like(builder.lower(root.get("name")), pattern),
                        builder.like(builder.lower(root.get("slug")), pattern),
                        builder.like(builder.lower(root.get("categorySlug")), pattern)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        Page<ServiceOffering> page = services.findAll(filters, pageable);
        List<UUID> ids = page.getContent().stream().map(ServiceOffering::getId).toList();
        if (ids.isEmpty()) return page.map(this::managedView);

        LocalDate today = LocalDate.now();
        var prices = new java.util.HashMap<UUID, BigDecimal>();
        for (var version : pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(ids)) {
            if (!version.getEffectiveFrom().isAfter(today)) {
                prices.putIfAbsent(version.getServiceId(),
                        version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice());
            }
        }
        var warranties = new java.util.HashMap<UUID, com.bashabondhu.warranty.domain.WarrantyPolicy>();
        warrantyPolicies.findAllByServiceIdInAndActiveTrueAndEffectiveFromLessThanEqual(ids, today)
                .forEach(policy -> warranties.put(policy.getServiceId(), policy));
        var included = taskMap(services.findIncludedTasksForServices(ids));
        var excluded = taskMap(services.findExcludedTasksForServices(ids));
        var requirements = taskMap(services.findRequirementsForServices(ids));

        return page.map(service -> {
            BigDecimal effectivePrice = prices.getOrDefault(service.getId(), service.getStartingPrice());
            if (service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.QUOTATION_REQUIRED
                    || service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.INSPECTION_REQUIRED)
                effectivePrice = null;
            var warranty = warranties.get(service.getId());
            return new ManagedServiceView(service.getId(), service.getCategorySlug(), service.getName(), service.getSlug(),
                    service.getDescription(), service.getPricingMethod(), effectivePrice, service.getEstimatedMinutes(),
                    included.getOrDefault(service.getId(), List.of()), excluded.getOrDefault(service.getId(), List.of()),
                    requirements.getOrDefault(service.getId(), List.of()), warranty != null,
                    warranty == null ? null : warranty.getDurationDays(), warranty == null ? null : warranty.getTerms(),
                    service.isActive(), service.getCreatedAt(), service.getUpdatedAt());
        });
    }

    private java.util.Map<UUID, List<String>> taskMap(List<ServiceOfferingRepository.ServiceTaskRow> rows) {
        var result = new java.util.HashMap<UUID, List<String>>();
        rows.forEach(row -> result.computeIfAbsent(row.getServiceId(), ignored -> new ArrayList<>()).add(row.getTask()));
        return result;
    }

    @Transactional
    public ManagedServiceView create(UUID actorId, ServiceOfferingRequest request, String remoteAddress) {
        requireActiveCategory(request.categorySlug());
        ensureSlugAvailable(request.slug(), null);
        ServiceOffering service = services.save(new ServiceOffering(request.categorySlug(), request.name(),
                request.slug(), request.description(), request.pricingMethod(), request.startingPrice(),
                request.estimatedMinutes(), request.includedTasks(), request.excludedTasks(), request.requirements(),
                false, false));
        audits.save(new AdminAuditRecord(actorId, "SERVICE_CREATED", "SERVICE", service.getId().toString(), null,
                describe(service), remoteAddress));
        return managedView(service);
    }

    @Transactional
    public ManagedServiceView update(UUID actorId, UUID id, ServiceOfferingRequest request, String remoteAddress) {
        ServiceOffering service = requireService(id);
        requireActiveCategory(request.categorySlug());
        ensureSlugAvailable(request.slug(), id);
        if (request.pricingMethod() != service.getPricingMethod())
            throw new ConflictException("Service pricing method is fixed after setup. Configure price amounts and dates in Pricing management.");
        String previous = describe(service);
        service.updateDetails(request.categorySlug(), request.name(), request.slug(), request.description(),
                request.pricingMethod(), service.getStartingPrice(), request.estimatedMinutes(), request.includedTasks(),
                request.excludedTasks(), request.requirements(), service.isWarrantyEligible());
        audits.save(new AdminAuditRecord(actorId, "SERVICE_UPDATED", "SERVICE", id.toString(), previous,
                describe(service), remoteAddress));
        return managedView(service);
    }

    @Transactional
    public ManagedServiceView changeStatus(UUID actorId, UUID id, ServiceStatusRequest request, String remoteAddress) {
        ServiceOffering service = requireService(id);
        if (service.isActive() != request.active()) {
            boolean previous = service.isActive();
            service.setActive(request.active());
            audits.save(new AdminAuditRecord(actorId, request.active() ? "SERVICE_ACTIVATED" : "SERVICE_DEACTIVATED",
                    "SERVICE", id.toString(), Boolean.toString(previous),
                    request.active() + ": " + request.reason().trim(), remoteAddress));
        }
        return managedView(service);
    }

    private void ensureSlugAvailable(String slug, UUID exceptId) {
        boolean conflict = exceptId == null ? services.existsBySlugIgnoreCase(slug.trim())
                : services.existsBySlugIgnoreCaseAndIdNot(slug.trim(), exceptId);
        if (conflict) throw new ConflictException("Another service already uses this slug.");
    }
    private void requireActiveCategory(String slug) {
        if (!categories.existsBySlugIgnoreCaseAndActiveTrue(slug.trim()))
            throw new ConflictException("Select an active service category.");
    }
    private ServiceOffering requireService(UUID id) { return services.findById(id).orElseThrow(() -> new NotFoundException("Service not found.")); }
    private String describe(ServiceOffering service) {
        return service.getCategorySlug()+" / "+service.getName()+" ("+service.getSlug()+"); pricing="+
                service.getPricingMethod()+"; startingPrice="+service.getStartingPrice()+"; minutes="+
                service.getEstimatedMinutes()+"; included="+service.getIncludedTasks()+"; excluded="+
                service.getExcludedTasks()+"; requirements="+service.getRequirements()+"; warranty="+
                service.isWarrantyEligible()+"; active="+service.isActive();
    }
    private ServiceView view(ServiceOffering service) {
        var warranty = warrantyPolicies.findByServiceIdAndActiveTrueAndEffectiveFromLessThanEqual(service.getId(), LocalDate.now()).orElse(null);
        return new ServiceView(service.getId(), service.getCategorySlug(), service.getName(), service.getSlug(),
                service.getDescription(), service.getPricingMethod(), service.getStartingPrice(), service.getEstimatedMinutes(),
                service.getIncludedTasks(), service.getExcludedTasks(), service.getRequirements(), warranty!=null,
                warranty==null?null:warranty.getDurationDays(),warranty==null?null:warranty.getTerms());
    }
    private ManagedServiceView managedView(ServiceOffering service) {
        BigDecimal effectivePrice = pricingVersions
                .findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(service.getId(), LocalDate.now())
                .map(version -> version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice())
                .orElse(service.getStartingPrice());
        if (service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.QUOTATION_REQUIRED
                || service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.INSPECTION_REQUIRED)
            effectivePrice = null;
        var warranty = warrantyPolicies.findByServiceIdAndActiveTrueAndEffectiveFromLessThanEqual(service.getId(), LocalDate.now()).orElse(null);
        return new ManagedServiceView(service.getId(), service.getCategorySlug(), service.getName(), service.getSlug(),
                service.getDescription(), service.getPricingMethod(), effectivePrice, service.getEstimatedMinutes(),
                service.getIncludedTasks(), service.getExcludedTasks(), service.getRequirements(),warranty!=null,
                warranty==null?null:warranty.getDurationDays(),warranty==null?null:warranty.getTerms(),
                service.isActive(), service.getCreatedAt(), service.getUpdatedAt());
    }
}
