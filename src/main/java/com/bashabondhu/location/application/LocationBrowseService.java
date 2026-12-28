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
        List<LocationNode> active = locations.findAllByOrderByLevelAscNameAsc().stream().filter(LocationNode::isActive).toList();
        Map<UUID, LocationNode> byId = new HashMap<>(); active.forEach(item -> byId.put(item.getId(), item));
        Map<UUID, ServiceAreaCoverage> coverage = new HashMap<>();
        coverageRepository.findAll().forEach(item -> coverage.put(item.getLocationId(), item));
        String term = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return active.stream().filter(item -> parentId == null || Objects.equals(item.getParentId(), parentId))
                .filter(item -> level == null || item.getLevel() == level)
                .filter(item -> term.isEmpty() || (item.getName() + " " + item.getCode()).toLowerCase(Locale.ROOT).contains(term))
                .map(item -> new LocationBrowseView(item.getId(), item.getParentId(), item.getName(), item.getCode(), item.getLevel(), status(item, byId, coverage)))
                .toList();
    }
    public ServiceCoverageStatus status(UUID locationId) {
        LocationNode location = locations.findById(locationId).orElse(null);
        if (location == null || !location.isActive()) return ServiceCoverageStatus.NOT_AVAILABLE;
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
        if (location == null || !location.isActive()) return List.of();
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
}
