package com.bashabondhu.catalog.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.catalog.api.AdditionalChargeRequest;
import com.bashabondhu.catalog.api.PricingServiceView;
import com.bashabondhu.catalog.api.PricingVersionView;
import com.bashabondhu.catalog.api.RegionalAdjustmentRequest;
import com.bashabondhu.catalog.api.ServicePricingRequest;
import com.bashabondhu.catalog.domain.PricingAdjustmentMode;
import com.bashabondhu.catalog.domain.PricingAdditionalCharge;
import com.bashabondhu.catalog.domain.PricingRegionalAdjustment;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.domain.ServicePricingVersion;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PricingManagementService {
    private final ServiceOfferingRepository services;
    private final ServicePricingVersionRepository pricingVersions;
    private final LocationRepository locations;
    private final AdminAuditRepository audits;

    public PricingManagementService(ServiceOfferingRepository services,
            ServicePricingVersionRepository pricingVersions, LocationRepository locations,
            AdminAuditRepository audits) {
        this.services = services;
        this.pricingVersions = pricingVersions;
        this.locations = locations;
        this.audits = audits;
    }

    @Transactional(readOnly = true)
    public Page<PricingServiceView> overview(String query, Boolean active, Pageable pageable) {
        Specification<ServiceOffering> filters = (root, criteria, builder) -> {
            List<jakarta.persistence.criteria.Predicate> terms = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                terms.add(builder.or(builder.like(builder.lower(root.get("name")), pattern),
                        builder.like(builder.lower(root.get("categorySlug")), pattern),
                        builder.like(builder.lower(root.get("slug")), pattern)));
            }
            if (active != null) terms.add(builder.equal(root.get("active"), active));
            return builder.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Page<ServiceOffering> page = services.findAll(filters, pageable);
        if (page.isEmpty()) return page.map(service -> null);
        List<UUID> ids = page.getContent().stream().map(ServiceOffering::getId).toList();
        List<ServicePricingVersion> versions = pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(ids);
        Map<UUID, List<ServicePricingVersion>> byService = new HashMap<>();
        versions.forEach(version -> byService.computeIfAbsent(version.getServiceId(), ignored -> new ArrayList<>()).add(version));
        Map<UUID, String> locationNames = locationNames(versions);
        LocalDate today = LocalDate.now();
        return page.map(service -> {
            List<ServicePricingVersion> serviceVersions = byService.getOrDefault(service.getId(), List.of());
            ServicePricingVersion current = serviceVersions.stream().filter(version -> !version.getEffectiveFrom().isAfter(today)).findFirst().orElse(null);
            ServicePricingVersion next = serviceVersions.stream().filter(version -> version.getEffectiveFrom().isAfter(today)).findFirst().orElse(null);
            return new PricingServiceView(service.getId(), service.getName(), service.getCategorySlug(), service.isActive(),
                    current == null ? null : toView(current, service, serviceVersions, locationNames, today),
                    next == null ? null : toView(next, service, serviceVersions, locationNames, today), serviceVersions.size());
        });
    }

    @Transactional(readOnly = true)
    public Page<PricingVersionView> history(UUID serviceId, Pageable pageable) {
        ServiceOffering service = requireService(serviceId);
        Page<ServicePricingVersion> page = pricingVersions.findByServiceIdOrderByEffectiveFromDesc(serviceId, pageable);
        Map<UUID, String> locationNames = locationNames(page.getContent());
        List<ServicePricingVersion> allVersions = pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(List.of(serviceId));
        LocalDate today = LocalDate.now();
        return page.map(version -> toView(version, service, allVersions, locationNames, today));
    }

    @Transactional
    public PricingVersionView createVersion(UUID actorId, UUID serviceId, ServicePricingRequest request, String remoteAddress) {
        ServiceOffering service = requireService(serviceId);
        validatePrices(request);
        if (pricingVersions.existsByServiceIdAndEffectiveFrom(serviceId, request.effectiveFrom()))
            throw new ConflictException("A pricing version already exists for this service and effective date.");

        List<PricingAdditionalCharge> charges = request.additionalCharges().stream()
                .map(charge -> new PricingAdditionalCharge(charge.name().trim(), charge.amount())).toList();
        Set<UUID> regionalIds = new HashSet<>();
        List<PricingRegionalAdjustment> adjustments = new ArrayList<>();
        for (RegionalAdjustmentRequest adjustment : request.regionalAdjustments()) {
            if (!regionalIds.add(adjustment.locationId()))
                throw new ConflictException("Each location can have only one adjustment in a pricing version.");
            LocationNode location = locations.findById(adjustment.locationId())
                    .orElseThrow(() -> new NotFoundException("A selected pricing location was not found."));
            if (!location.isActive()) throw new ConflictException("Regional pricing can only target active locations.");
            if (adjustment.mode() == PricingAdjustmentMode.PERCENTAGE
                    && adjustment.value().abs().compareTo(new BigDecimal("100.00")) > 0)
                throw new ConflictException("Percentage adjustments must be between -100 and 100.");
            adjustments.add(new PricingRegionalAdjustment(location.getId(), adjustment.mode(), adjustment.value(),
                    adjustment.note() == null ? null : adjustment.note().trim()));
        }

        ServicePricingVersion version = pricingVersions.save(new ServicePricingVersion(serviceId,
                request.effectiveFrom(), request.defaultPrice(), request.minimumPrice(), request.startingPrice(),
                request.inspectionFee(), charges, adjustments, actorId, request.reason().trim()));
        String previous = pricingVersions.findByServiceIdOrderByEffectiveFromDesc(serviceId,
                Pageable.ofSize(1)).stream().findFirst().map(this::summary).orElse("No previous pricing version");
        audits.save(new AdminAuditRecord(actorId, "SERVICE_PRICING_VERSION_CREATED", "SERVICE_PRICING",
                version.getId().toString(), previous, summary(version) + "; reason=" + request.reason().trim(), remoteAddress));
        Map<UUID, String> names = locationNames(List.of(version));
        List<ServicePricingVersion> all = pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(List.of(serviceId));
        return toView(version, service, all, names, LocalDate.now());
    }

    private void validatePrices(ServicePricingRequest request) {
        if (request.minimumPrice().compareTo(request.defaultPrice()) > 0)
            throw new ConflictException("Minimum price cannot exceed the default service price.");
        if (request.startingPrice() != null && request.startingPrice().compareTo(request.minimumPrice()) < 0)
            throw new ConflictException("Starting price cannot be below the minimum price.");
        if (request.additionalCharges().stream().map(AdditionalChargeRequest::name)
                .map(String::trim).map(String::toLowerCase).distinct().count() != request.additionalCharges().size())
            throw new ConflictException("Additional charge names must be unique within a pricing version.");
    }

    private ServiceOffering requireService(UUID id) {
        return services.findById(id).orElseThrow(() -> new NotFoundException("Service not found."));
    }

    private Map<UUID, String> locationNames(List<ServicePricingVersion> versions) {
        Set<UUID> ids = new HashSet<>();
        versions.forEach(version -> version.getRegionalAdjustments().forEach(adjustment -> ids.add(adjustment.getLocationId())));
        Map<UUID, String> names = new HashMap<>();
        if (!ids.isEmpty()) locations.findAllById(ids).forEach(location -> names.put(location.getId(), location.getName()));
        return names;
    }

    private PricingVersionView toView(ServicePricingVersion version, ServiceOffering service,
            List<ServicePricingVersion> allVersions, Map<UUID, String> locationNames, LocalDate today) {
        String lifecycle = version.getEffectiveFrom().isAfter(today) ? "SCHEDULED"
                : allVersions.stream().filter(item -> !item.getEffectiveFrom().isAfter(today))
                        .map(ServicePricingVersion::getEffectiveFrom).max(LocalDate::compareTo)
                        .filter(version.getEffectiveFrom()::equals).isPresent() ? "CURRENT" : "SUPERSEDED";
        List<PricingVersionView.AdditionalChargeView> charges = version.getAdditionalCharges().stream()
                .map(item -> new PricingVersionView.AdditionalChargeView(item.getName(), item.getAmount())).toList();
        List<PricingVersionView.RegionalAdjustmentView> adjustments = version.getRegionalAdjustments().stream()
                .map(item -> new PricingVersionView.RegionalAdjustmentView(item.getLocationId(),
                        locationNames.get(item.getLocationId()), item.getMode(), item.getValue(), item.getNote())).toList();
        return new PricingVersionView(version.getId(), service.getId(), service.getName(), service.getCategorySlug(),
                version.getEffectiveFrom(), lifecycle, version.getDefaultPrice(), version.getMinimumPrice(),
                version.getStartingPrice(), version.getInspectionFee(), charges, adjustments, version.getReason(),
                version.getCreatedBy(), version.getCreatedAt());
    }

    private String summary(ServicePricingVersion version) {
        return "effectiveFrom=" + version.getEffectiveFrom() + "; default=" + version.getDefaultPrice()
                + "; minimum=" + version.getMinimumPrice() + "; starting=" + version.getStartingPrice()
                + "; inspection=" + version.getInspectionFee() + "; additionalCharges=" + version.getAdditionalCharges().size()
                + "; regionalAdjustments=" + version.getRegionalAdjustments().size();
    }
}
