package com.bashabondhu.catalog.application;

import com.bashabondhu.catalog.api.ServiceView;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class CatalogService {
    private final ServiceOfferingRepository services;

    public CatalogService(ServiceOfferingRepository services) { this.services = services; }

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
        return new ServiceView(service.getId(), service.getCategorySlug(), service.getName(), service.getSlug(),
                service.getDescription(), service.getPricingMethod(), service.getStartingPrice(), service.getEstimatedMinutes());
    }
}
