package com.bashabondhu.servicearea.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.servicearea.api.ProviderAreaAvailabilityView;
import com.bashabondhu.servicearea.api.ProviderAvailabilityRequest;
import com.bashabondhu.servicearea.api.ServiceAreaCoverageRequest;
import com.bashabondhu.servicearea.api.ServiceAreaDashboardView;
import com.bashabondhu.servicearea.api.ServiceAreaOptionsView;
import com.bashabondhu.servicearea.api.ServiceAreaView;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceAreaManagementService {
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;
    private final ProviderAreaAvailabilityRepository providerAvailability;
    private final UserAccountRepository users;
    private final ManagerProfileRepository managerProfiles;
    private final AdminAuditRepository audits;

    public ServiceAreaManagementService(LocationRepository locations, ServiceAreaCoverageRepository coverages,
            ProviderAreaAvailabilityRepository providerAvailability, UserAccountRepository users,
            ManagerProfileRepository managerProfiles, AdminAuditRepository audits) {
        this.locations = locations;
        this.coverages = coverages;
        this.providerAvailability = providerAvailability;
        this.users = users;
        this.managerProfiles = managerProfiles;
        this.audits = audits;
    }

    @Transactional(readOnly = true)
    public ServiceAreaDashboardView list() {
        List<LocationNode> activeLocations = locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(LocationNode::isActive).toList();
        Map<UUID, LocationNode> locationById = new HashMap<>();
        activeLocations.forEach(location -> locationById.put(location.getId(), location));
        Set<UUID> parentLocationIds = activeLocations.stream().map(LocationNode::getParentId)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        Map<UUID, ServiceAreaCoverage> coverageByLocation = new HashMap<>();
        coverages.findAll().forEach(coverage -> coverageByLocation.put(coverage.getLocationId(), coverage));
        Map<UUID, List<ProviderAreaAvailability>> availabilityByLocation = new HashMap<>();
        List<ProviderAreaAvailability> assignments = providerAvailability.findAllByOrderByUpdatedAtDesc();
        assignments.forEach(assignment -> availabilityByLocation.computeIfAbsent(assignment.getLocationId(), ignored -> new ArrayList<>()).add(assignment));
        Set<UUID> activeProviderIds = users.findByRoleAndStatusOrderByFullNameAsc(Role.PROVIDER, AccountStatus.ACTIVE)
                .stream().map(UserAccount::getId).collect(java.util.stream.Collectors.toSet());

        Set<UUID> managerAndOperatorIds = new HashSet<>();
        coverageByLocation.values().forEach(coverage -> {
            if (coverage.getManagerId() != null) managerAndOperatorIds.add(coverage.getManagerId());
            if (coverage.getRegionalOperatorId() != null) managerAndOperatorIds.add(coverage.getRegionalOperatorId());
        });
        Map<UUID, UserAccount> assignedStaff = new HashMap<>();
        users.findAllById(managerAndOperatorIds).forEach(user -> assignedStaff.put(user.getId(), user));

        int coveredCount = 0;
        int unservedLeaves = 0;
        int availableProviders = 0;
        List<ServiceAreaView> result = new ArrayList<>(activeLocations.size());
        for (LocationNode location : activeLocations) {
            ServiceAreaCoverage explicit = coverageByLocation.get(location.getId());
            ServiceAreaCoverage resolved = resolveCoverage(location, locationById, coverageByLocation);
            ServiceCoverageStatus resolvedStatus = resolved == null ? ServiceCoverageStatus.NOT_AVAILABLE : resolved.getStatus();
            boolean covered = resolvedStatus == ServiceCoverageStatus.ACTIVE;
            if (covered) coveredCount++;
            boolean leaf = !parentLocationIds.contains(location.getId());
            if (leaf && !covered) unservedLeaves++;

            List<ProviderAreaAvailability> areaProviders = availabilityByLocation.getOrDefault(location.getId(), List.of());
            int assignedCount = areaProviders.size();
            int availableCount = (int) areaProviders.stream()
                    .filter(ProviderAreaAvailability::isAvailable)
                    .filter(assignment -> activeProviderIds.contains(assignment.getProviderId())).count();
            availableProviders += availableCount;
            LocationNode source = resolved == null ? null : locationById.get(resolved.getLocationId());
            UUID operatorId = resolved == null ? location.getRegionalOperatorId() : resolved.getRegionalOperatorId();
            UserAccount manager = resolved == null ? null : assignedStaff.get(resolved.getManagerId());
            UserAccount operator = assignedStaff.get(operatorId);
            result.add(new ServiceAreaView(location.getId(), location.getParentId(), location.getName(), location.getCode(),
                    location.getLevel(), location.isActive(), explicit != null, explicit == null ? null : explicit.isActive(),
                    explicit == null ? null : explicit.getStatus(), resolvedStatus, covered,
                    source == null ? null : source.getId(), source == null ? null : source.getName(),
                    manager == null ? null : manager.getId(), manager == null ? null : manager.getFullName(),
                    operatorId, operator == null ? null : operator.getFullName(), assignedCount, availableCount));
        }
        return new ServiceAreaDashboardView(activeLocations.size(), coveredCount, unservedLeaves, availableProviders,
                result, result.size(), result.isEmpty() ? 0 : 1, 0, result.size());
    }

    @Transactional(readOnly = true)
    public ServiceAreaDashboardView page(String query, String coverageFilter, int requestedPage, int requestedSize) {
        ServiceAreaDashboardView dashboard = list();
        Map<UUID, ServiceAreaView> byId = new HashMap<>();
        dashboard.locations().forEach(location -> byId.put(location.locationId(), location));
        String term = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<ServiceAreaView> filtered = dashboard.locations().stream()
                .filter(location -> term.isEmpty() || locationPath(location, byId).toLowerCase(Locale.ROOT).contains(term)
                        || location.code().toLowerCase(Locale.ROOT).contains(term))
                .filter(location -> coverageFilter == null || coverageFilter.isBlank() || coverageFilter.equalsIgnoreCase("ALL")
                        || location.coverageStatus().name().equalsIgnoreCase(coverageFilter))
                .toList();
        int size = Math.max(1, Math.min(requestedSize, 100));
        int total = filtered.size();
        int pages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
        int page = pages == 0 ? 0 : Math.min(Math.max(0, requestedPage), pages - 1);
        int from = Math.min(page * size, total);
        int to = Math.min(from + size, total);
        return new ServiceAreaDashboardView(dashboard.activeLocations(), dashboard.coveredLocations(),
                dashboard.unservedLeafLocations(), dashboard.availableProviders(), filtered.subList(from, to), total,
                pages, page, size);
    }

    private String locationPath(ServiceAreaView location, Map<UUID, ServiceAreaView> byId) {
        List<String> names = new ArrayList<>();
        ServiceAreaView cursor = location;
        while (cursor != null) {
            names.add(cursor.name());
            cursor = cursor.parentId() == null ? null : byId.get(cursor.parentId());
        }
        return String.join(" / ", names);
    }

    @Transactional(readOnly = true)
    public ServiceAreaOptionsView options() {
        return new ServiceAreaOptionsView(staffOptions(Role.SERVICE_MANAGER), staffOptions(Role.REGIONAL_OPERATOR));
    }

    @Transactional
    public ServiceAreaView configure(UUID actorId, UUID locationId, ServiceAreaCoverageRequest request, String remoteAddress) {
        LocationNode location = requireActiveLocation(locationId);
        validateStaff(request.managerId(), Role.SERVICE_MANAGER);
        validateStaff(request.regionalOperatorId(), Role.REGIONAL_OPERATOR);
        ServiceCoverageStatus status = request.status() == null
                ? request.active() ? ServiceCoverageStatus.ACTIVE : ServiceCoverageStatus.NOT_AVAILABLE
                : request.status();
        ServiceAreaCoverage coverage = coverages.findByLocationId(locationId).orElse(null);
        String before = coverage == null ? "No explicit coverage rule" : describe(coverage);
        if (coverage == null) coverage = new ServiceAreaCoverage(locationId, status == ServiceCoverageStatus.ACTIVE, request.managerId(), request.regionalOperatorId());
        coverage.update(status, request.managerId(), request.regionalOperatorId());
        coverage = coverages.save(coverage);
        String action = "SERVICE_AREA_COVERAGE_" + status.name();
        audits.save(new AdminAuditRecord(actorId, action, "SERVICE_AREA", locationId.toString(), before,
                describe(coverage) + "; reason=" + request.reason().trim(), remoteAddress));
        return list().locations().stream().filter(area -> area.locationId().equals(location.getId())).findFirst()
                .orElseThrow(() -> new NotFoundException("Service area not found."));
    }

    @Transactional(readOnly = true)
    public Page<ProviderAreaAvailabilityView> providers(UUID locationId, String query, Pageable pageable) {
        requireActiveLocation(locationId);
        Map<UUID, ProviderAreaAvailability> assignments = new HashMap<>();
        providerAvailability.findAllByLocationId(locationId).forEach(item -> assignments.put(item.getProviderId(), item));
        return users.search(query, Role.PROVIDER, null, pageable).map(provider -> {
            ProviderAreaAvailability assignment = assignments.get(provider.getId());
            return new ProviderAreaAvailabilityView(provider.getId(), provider.getFullName(), provider.getEmail(),
                    provider.getStatus(), assignment != null, assignment != null && assignment.isAvailable()
                    && provider.getStatus() == AccountStatus.ACTIVE);
        });
    }

    @Transactional
    public ProviderAreaAvailabilityView setProviderAvailability(UUID actorId, UUID locationId, UUID providerId,
            ProviderAvailabilityRequest request, String remoteAddress) {
        requireActiveLocation(locationId);
        UserAccount provider = users.findById(providerId)
                .filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider not found."));
        if (request.available() && provider.getStatus() != AccountStatus.ACTIVE)
            throw new ConflictException("Only active providers can be marked available in an area.");
        if (request.available() && !isCovered(locationId))
            throw new ConflictException("Activate service coverage for this location before marking a provider available.");
        ProviderAreaAvailability assignment = providerAvailability.findByProviderIdAndLocationId(providerId, locationId).orElse(null);
        String before = assignment == null ? "Not assigned" : Boolean.toString(assignment.isAvailable());
        if (assignment == null) assignment = new ProviderAreaAvailability(providerId, locationId, request.available());
        else assignment.setAvailable(request.available());
        providerAvailability.save(assignment);
        audits.save(new AdminAuditRecord(actorId, request.available() ? "PROVIDER_AREA_MARKED_AVAILABLE" : "PROVIDER_AREA_MARKED_UNAVAILABLE",
                "SERVICE_AREA_PROVIDER", locationId + ":" + providerId, before,
                request.available() + "; reason=" + request.reason().trim(), remoteAddress));
        return new ProviderAreaAvailabilityView(provider.getId(), provider.getFullName(), provider.getEmail(), provider.getStatus(),
                true, request.available() && provider.getStatus() == AccountStatus.ACTIVE);
    }

    private List<ServiceAreaOptionsView.StaffOption> staffOptions(Role role) {
        return users.findByRoleAndStatusOrderByFullNameAsc(role, AccountStatus.ACTIVE).stream()
                .filter(user -> role != Role.SERVICE_MANAGER || managerProfiles.existsById(user.getId()))
                .map(user -> new ServiceAreaOptionsView.StaffOption(user.getId(), user.getFullName(), user.getEmail())).toList();
    }

    private void validateStaff(UUID id, Role role) {
        if (id == null) return;
        UserAccount user = users.findById(id).orElseThrow(() -> new ConflictException("Selected staff account is unavailable."));
        if (user.getRole() != role || user.getStatus() != AccountStatus.ACTIVE)
            throw new ConflictException("Select an active " + role.name().toLowerCase().replace('_', ' ') + ".");
        if (role == Role.SERVICE_MANAGER && !managerProfiles.existsById(id))
            throw new ConflictException("The selected service manager has no manager profile.");
    }

    private ServiceAreaCoverage resolveCoverage(LocationNode location, Map<UUID, LocationNode> locationById,
            Map<UUID, ServiceAreaCoverage> coverageByLocation) {
        LocationNode cursor = location;
        while (cursor != null) {
            ServiceAreaCoverage coverage = coverageByLocation.get(cursor.getId());
            if (coverage != null) return coverage;
            cursor = cursor.getParentId() == null ? null : locationById.get(cursor.getParentId());
        }
        return null;
    }

    private LocationNode requireActiveLocation(UUID id) {
        LocationNode location = locations.findById(id).orElseThrow(() -> new NotFoundException("Location not found."));
        if (!location.isActive()) throw new ConflictException("Service coverage can only be configured for an active location.");
        return location;
    }
    private boolean isCovered(UUID locationId) {
        LocationNode cursor = locations.findById(locationId).orElse(null);
        while (cursor != null) {
            ServiceAreaCoverage coverage = coverages.findByLocationId(cursor.getId()).orElse(null);
            if (coverage != null) return coverage.getStatus() == ServiceCoverageStatus.ACTIVE;
            cursor = cursor.getParentId() == null ? null : locations.findById(cursor.getParentId()).orElse(null);
        }
        return false;
    }
    private String describe(ServiceAreaCoverage coverage) {
        return "status=" + coverage.getStatus() + "; manager=" + coverage.getManagerId()
                + "; regionalOperator=" + coverage.getRegionalOperatorId();
    }
}
