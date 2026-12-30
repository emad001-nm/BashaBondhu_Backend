package com.bashabondhu.location.application;

import com.bashabondhu.location.api.LocationBrowseView;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LocationBrowseService {
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverageRepository;
    public LocationBrowseService(LocationRepository locations, ServiceAreaCoverageRepository coverageRepository) {
        this.locations = locations; this.coverageRepository = coverageRepository;
    }
    public List<LocationBrowseView> browse(UUID parentId, com.bashabondhu.location.domain.LocationLevel level, String query) {
        List<LocationNode> candidates;
        if (parentId != null) {
            LocationNode parent = locations.findById(parentId).orElse(null);
            if (parent == null || !hasActiveAncestors(parent)) return List.of();
            candidates = locations.findByParentIdOrderByNameAsc(parentId);
        }
        else if (level != null) candidates = locations.findByLevelAndActiveTrueOrderByNameAsc(level);
        else candidates = locations.findByParentIdIsNullOrderByNameAsc();
        String term = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<LocationNode> active = candidates.stream().filter(LocationNode::isActive)
                .filter(item -> level == null || item.getLevel() == level)
                .filter(item -> term.isEmpty() || (item.getName() + " " + item.getCode()).toLowerCase(Locale.ROOT).contains(term))
                .toList();
        Map<UUID, LocationNode> byId = ancestorsFor(active);
        Map<UUID, ServiceAreaCoverage> coverage = coverageFor(byId.keySet());
        return active.stream().map(item -> new LocationBrowseView(item.getId(), item.getParentId(), item.getName(), item.getCode(), item.getLevel(), status(item, byId, coverage))).toList();
    }
    public ServiceCoverageStatus status(UUID locationId) {
        LocationNode location = locations.findById(locationId).orElse(null);
        if (location == null || !hasActiveAncestors(location)) return ServiceCoverageStatus.NOT_AVAILABLE;
        Map<UUID, LocationNode> byId = new HashMap<>();
        for (LocationNode cursor = location; cursor != null; cursor = cursor.getParentId() == null ? null : locations.findById(cursor.getParentId()).orElse(null)) byId.put(cursor.getId(), cursor);
        Map<UUID, ServiceAreaCoverage> coverage = new HashMap<>();
        if (!byId.isEmpty()) {
            coverageRepository.findByLocationIdIn(byId.keySet()).forEach(item -> coverage.put(item.getLocationId(), item));
        }
        return status(location, byId, coverage);
    }
    public List<LocationBrowseView> path(UUID locationId) {
        LocationNode location = locations.findById(locationId).orElse(null);
        if (location == null || !hasActiveAncestors(location)) return List.of();
        List<LocationNode> nodes = new ArrayList<>();
        for (LocationNode cursor = location; cursor != null; cursor = cursor.getParentId() == null ? null : locations.findById(cursor.getParentId()).orElse(null)) {
            if (!cursor.isActive()) return List.of();
            nodes.add(cursor);
        }
        Collections.reverse(nodes);
        Map<UUID, LocationNode> byId = new HashMap<>(); nodes.forEach(item -> byId.put(item.getId(), item));
        Map<UUID, ServiceAreaCoverage> coverage = new HashMap<>();
        if (!byId.isEmpty()) {
            coverageRepository.findByLocationIdIn(byId.keySet()).forEach(item -> coverage.put(item.getLocationId(), item));
        }
        return nodes.stream().map(item -> new LocationBrowseView(item.getId(), item.getParentId(), item.getName(), item.getCode(), item.getLevel(), status(item, byId, coverage))).toList();
    }
    private ServiceCoverageStatus status(LocationNode location, Map<UUID, LocationNode> byId, Map<UUID, ServiceAreaCoverage> coverage) {
        LocationNode cursor = location;
        while (cursor != null) {
            ServiceAreaCoverage rule = coverage.get(cursor.getId());
            if (rule != null) return rule.getStatus();
            cursor = cursor.getParentId() == null ? null : byId.get(cursor.getParentId());
        }
        return ServiceCoverageStatus.NOT_AVAILABLE;
    }
    private Map<UUID, LocationNode> ancestorsFor(Collection<LocationNode> nodes) {
        Map<UUID, LocationNode> result = new HashMap<>();
        Set<UUID> next = new HashSet<>();
        for (LocationNode node : nodes) {
            result.put(node.getId(), node);
            if (node.getParentId() != null) next.add(node.getParentId());
        }
        for (int depth = 0; depth < 6 && !next.isEmpty(); depth++) {
            List<LocationNode> parents = locations.findAllById(next);
            next = new HashSet<>();
            for (LocationNode parent : parents) {
                result.put(parent.getId(), parent);
                if (parent.getParentId() != null && !result.containsKey(parent.getParentId())) next.add(parent.getParentId());
            }
        }
        return result;
    }

    private boolean hasActiveAncestors(LocationNode location) {
        LocationNode cursor = location;
        while (cursor != null) {
            if (!cursor.isActive()) return false;
            if (cursor.getParentId() == null) return true;
            cursor = locations.findById(cursor.getParentId()).orElse(null);
            if (cursor == null) return false;
        }
        return false;
    }
    private Map<UUID, ServiceAreaCoverage> coverageFor(Collection<UUID> locationIds) {
        Map<UUID, ServiceAreaCoverage> result = new HashMap<>();
        if (!locationIds.isEmpty()) coverageRepository.findByLocationIdIn(locationIds)
                .forEach(item -> result.put(item.getLocationId(), item));
        return result;
    }
}
