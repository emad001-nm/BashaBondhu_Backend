package com.bashabondhu.catalog.application;

import com.bashabondhu.catalog.api.ServiceView;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.warranty.persistence.WarrantyPolicyRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.location.domain.LocationNode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.time.LocalDate;
import java.math.BigDecimal;

@Service
public class CatalogService {
    private final ServiceOfferingRepository services;
    private final ServicePricingVersionRepository pricingVersions;
    private final WarrantyPolicyRepository warrantyPolicies;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;

    public CatalogService(ServiceOfferingRepository services, ServicePricingVersionRepository pricingVersions,
                          WarrantyPolicyRepository warrantyPolicies, LocationRepository locations,
                          ServiceAreaCoverageRepository coverages) {
        this.services = services;
        this.pricingVersions = pricingVersions;
        this.warrantyPolicies = warrantyPolicies;
        this.locations = locations;
        this.coverages = coverages;
    }

    @Transactional(readOnly = true)
    public Page<ServiceView> browse(String category, UUID locationId, Pageable pageable) {
        if (locationId != null && coverageStatus(locationId) != ServiceCoverageStatus.ACTIVE) return Page.empty(pageable);
        Page<ServiceOffering> page = category == null || category.isBlank()
                ? services.findByActiveTrue(pageable)
                : services.findByActiveTrueAndCategorySlugIgnoreCase(category.trim(), pageable);
        return page.map(this::toView);
    }

    @Transactional(readOnly = true)
    public ServiceView get(UUID id) {
        return services.findByIdAndActiveTrue(id).map(this::toView)
                .orElseThrow(() -> new NotFoundException("Service not found."));
    }

    @Transactional(readOnly = true)
    public ServiceView get(UUID id, UUID locationId) {
        if (locationId != null && coverageStatus(locationId) != ServiceCoverageStatus.ACTIVE)
            throw new ConflictException("Services are not bookable in the selected location.");
        return get(id);
    }

    private ServiceCoverageStatus coverageStatus(UUID locationId) {
        LocationNode cursor = locations.findById(locationId).orElse(null);
        if (cursor == null || !cursor.isActive()) return ServiceCoverageStatus.NOT_AVAILABLE;
        while (cursor != null) {
            var rule = coverages.findByLocationId(cursor.getId()).orElse(null);
            if (rule != null) return rule.getStatus();
            cursor = cursor.getParentId() == null ? null : locations.findById(cursor.getParentId()).orElse(null);
        }
        return ServiceCoverageStatus.NOT_AVAILABLE;
    }

    private ServiceView toView(ServiceOffering service) {
        BigDecimal effectiveStartingPrice = pricingVersions
                .findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(service.getId(), LocalDate.now())
                .map(version -> version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice())
                .orElse(service.getStartingPrice());
        if (service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.QUOTATION_REQUIRED
                || service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.INSPECTION_REQUIRED)
            effectiveStartingPrice = null;
        var warranty = warrantyPolicies.findByServiceIdAndActiveTrueAndEffectiveFromLessThanEqual(service.getId(), LocalDate.now()).orElse(null);
        return new ServiceView(service.getId(), service.getCategorySlug(), service.getName(), service.getSlug(),
                service.getDescription(), service.getPricingMethod(), effectiveStartingPrice, service.getEstimatedMinutes(),
                service.getIncludedTasks(), service.getExcludedTasks(), service.getRequirements(), warranty != null,
                warranty == null ? null : warranty.getDurationDays(), warranty == null ? null : warranty.getTerms());
    }
}
