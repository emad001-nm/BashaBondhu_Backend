package com.bashabondhu.catalog.application;

import com.bashabondhu.catalog.api.ServiceView;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.common.exception.NotFoundException;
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

    public CatalogService(ServiceOfferingRepository services, ServicePricingVersionRepository pricingVersions) {
        this.services = services;
        this.pricingVersions = pricingVersions;
    }

    @Transactional(readOnly = true)
    public Page<ServiceView> browse(String category, Pageable pageable) {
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

    private ServiceView toView(ServiceOffering service) {
        BigDecimal effectiveStartingPrice = pricingVersions
                .findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(service.getId(), LocalDate.now())
                .map(version -> version.getStartingPrice() == null ? version.getDefaultPrice() : version.getStartingPrice())
                .orElse(service.getStartingPrice());
        if (service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.QUOTATION_REQUIRED
                || service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.INSPECTION_REQUIRED)
            effectiveStartingPrice = null;
        return new ServiceView(service.getId(), service.getCategorySlug(), service.getName(), service.getSlug(),
                service.getDescription(), service.getPricingMethod(), effectiveStartingPrice, service.getEstimatedMinutes(),
                service.getIncludedTasks(), service.getExcludedTasks(), service.getRequirements(), service.isWarrantyEligible());
    }
}
