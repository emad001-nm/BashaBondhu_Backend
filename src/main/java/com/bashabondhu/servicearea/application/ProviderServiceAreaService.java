package com.bashabondhu.servicearea.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.location.application.LocationBrowseService;
import com.bashabondhu.location.api.LocationBrowseView;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.servicearea.api.ProviderServiceAreaView;
import com.bashabondhu.servicearea.api.ProviderServiceAreasRequest;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderServiceAreaService {
    private final LocationBrowseService locationBrowse;
    private final LocationRepository locations;
    private final ProviderAreaAvailabilityRepository areas;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    public ProviderServiceAreaService(LocationBrowseService locationBrowse, LocationRepository locations,
            ProviderAreaAvailabilityRepository areas, UserAccountRepository users, AdminAuditRepository audits) {
        this.locationBrowse = locationBrowse; this.locations = locations; this.areas = areas; this.users = users; this.audits = audits;
    }
    @Transactional(readOnly = true)
    public List<ProviderServiceAreaView> mine(UUID providerId) {
        requireProvider(providerId);
        Map<UUID, ProviderAreaAvailability> assigned = new HashMap<>();
        areas.findByProviderId(providerId).forEach(item -> assigned.put(item.getLocationId(), item));
        return locationBrowse.browse(null, null, null).stream().map(location -> toView(location, assigned.get(location.id()))).toList();
    }
    @Transactional
    public List<ProviderServiceAreaView> update(UUID providerId, ProviderServiceAreasRequest request, String remoteAddress) {
        var provider = requireProvider(providerId);
        Set<UUID> selected = new HashSet<>();
        List<LocationBrowseView> activeLocations = locationBrowse.browse(null, null, null);
        for (var item : request.areas()) {
            if (!selected.add(item.locationId())) throw new ConflictException("A service area can only be selected once.");
            LocationBrowseView location = activeLocations.stream()
                    .filter(row -> row.id().equals(item.locationId())).findFirst()
                    .orElseThrow(() -> new ConflictException("Select an active location from the location list."));
            if (location.serviceStatus() != ServiceCoverageStatus.ACTIVE)
                throw new ConflictException(location.name() + " does not currently have active service coverage.");
        }
        Map<UUID, ProviderAreaAvailability> existing = new HashMap<>();
        areas.findByProviderId(providerId).forEach(item -> existing.put(item.getLocationId(), item));
        for (ProviderAreaAvailability item : existing.values()) {
            boolean shouldBeAvailable = selected.contains(item.getLocationId()) && provider.getStatus() == AccountStatus.ACTIVE;
            if (item.isAvailable() != shouldBeAvailable || !selected.contains(item.getLocationId())) {
                boolean previous = item.isAvailable(); item.setAvailable(shouldBeAvailable);
                if (!selected.contains(item.getLocationId())) item.setTravelDistanceKm(null);
                areas.save(item);
                audits.save(new AdminAuditRecord(providerId, shouldBeAvailable ? "PROVIDER_AREA_ENABLED" : "PROVIDER_AREA_DISABLED",
                        "SERVICE_AREA", item.getLocationId().toString(), Boolean.toString(previous),
                        "available=" + shouldBeAvailable, remoteAddress));
            }
        }
        for (var selection : request.areas()) {
            ProviderAreaAvailability item = existing.get(selection.locationId());
            boolean available = provider.getStatus() == AccountStatus.ACTIVE;
            if (item == null) {
                item = new ProviderAreaAvailability(providerId, selection.locationId(), available);
                areas.save(item);
            }
            item.setAvailable(available);
            item.setTravelDistanceKm(selection.travelDistanceKm());
            areas.save(item);
        }
        return mine(providerId);
    }
    private ProviderServiceAreaView toView(LocationBrowseView location, ProviderAreaAvailability assignment) {
        boolean selected = assignment != null;
        return new ProviderServiceAreaView(location.id(), location.parentId(), location.name(), location.code(),
                location.level(), location.serviceStatus(), selected,
                assignment != null && assignment.isAvailable() && location.serviceStatus() == ServiceCoverageStatus.ACTIVE,
                assignment == null ? null : assignment.getTravelDistanceKm());
    }
    private com.bashabondhu.auth.domain.UserAccount requireProvider(UUID id) {
        return users.findById(id).filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new ConflictException("Provider account not found."));
    }
}
