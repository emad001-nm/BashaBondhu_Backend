package com.bashabondhu.location.api;

import com.bashabondhu.location.application.LocationBrowseService;
import com.bashabondhu.location.domain.LocationLevel;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.cache.annotation.Cacheable;

@RestController
@RequestMapping("/api/v1/locations")
public class LocationBrowseController {
    private final LocationBrowseService locations;
    public LocationBrowseController(LocationBrowseService locations) { this.locations = locations; }
    @GetMapping
    @Cacheable(cacheNames = "public-locations", key = "(#parentId == null ? 'root' : #parentId.toString()) + ':' + (#level == null ? 'all' : #level.name())", condition = "#q == null or #q.trim().isEmpty()")
    public List<LocationBrowseView> browse(@RequestParam(required = false) UUID parentId,
            @RequestParam(required = false) LocationLevel level, @RequestParam(required = false) @Size(max = 120) String q) {
        return locations.browse(parentId, level, q);
    }
    @GetMapping("/{locationId}/path")
    @Cacheable(cacheNames = "public-location-path", key = "#locationId")
    public List<LocationBrowseView> path(@PathVariable UUID locationId) {
        return locations.path(locationId);
    }
}
