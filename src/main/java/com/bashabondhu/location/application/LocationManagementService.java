package com.bashabondhu.location.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.api.LocationImportRequest;
import com.bashabondhu.location.api.LocationRequest;
import com.bashabondhu.location.api.LocationView;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.mongodb.core.MongoTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LocationManagementService {
    private final LocationRepository locations;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final MongoTemplate mongoTemplate;

    public LocationManagementService(LocationRepository locations, UserAccountRepository users, AdminAuditRepository audits,
            MongoTemplate mongoTemplate) {
        this.locations = locations; this.users = users; this.audits = audits; this.mongoTemplate = mongoTemplate;
    }

    @Transactional(readOnly = true)
    public List<LocationView> list() { return locations.findAllByOrderByLevelAscNameAsc().stream().map(this::view).toList(); }

    @Transactional(readOnly = true)
    public List<LocationView> children(UUID parentId) {
        if (parentId == null) return locations.findByParentIdIsNullOrderByNameAsc().stream().map(this::view).toList();
        requireLocation(parentId);
        return locations.findByParentIdOrderByNameAsc(parentId).stream().map(this::view).toList();
    }

    @Transactional
    public LocationView create(UUID actorId, LocationRequest request, String remoteAddress) {
        validateParent(request.parentId(), request.level());
        validateOperator(request.regionalOperatorId());
        validateUnique(request.parentId(), request.code(), null);
        LocationNode node = locations.save(new LocationNode(request.parentId(), request.name().trim(),
                request.code().trim(), request.level(), request.regionalOperatorId()));
        audit(actorId, "LOCATION_CREATED", node, null, describe(node), remoteAddress);
        return view(node);
    }

    @Transactional
    public LocationView update(UUID actorId, UUID id, LocationRequest request, String remoteAddress) {
        LocationNode node = requireLocation(id);
        if (!java.util.Objects.equals(node.getParentId(), request.parentId()) || node.getLevel() != request.level()) {
            throw new ConflictException("Location hierarchy cannot be changed after creation. Create it under the correct parent instead.");
        }
        validateOperator(request.regionalOperatorId());
        validateUnique(request.parentId(), request.code(), id);
        String before = describe(node);
        node.update(request.name().trim(), request.code().trim(), request.regionalOperatorId());
        locations.save(node);
        audit(actorId, "LOCATION_UPDATED", node, before, describe(node), remoteAddress);
        return view(node);
    }

    @Transactional
    public LocationView changeStatus(UUID actorId, UUID id, boolean active, String reason, String remoteAddress) {
        LocationNode node = requireLocation(id);
        if (!active && locations.existsByParentId(id)) throw new ConflictException("Move or deactivate child locations before deactivating this location.");
        if (node.isActive() == active) return view(node);
        String before = node.isActive() ? "ACTIVE" : "INACTIVE";
        node.setActive(active);
        locations.save(node);
        audit(actorId, active ? "LOCATION_ACTIVATED" : "LOCATION_DEACTIVATED", node, before,
                (active ? "ACTIVE" : "INACTIVE") + ": " + reason.trim(), remoteAddress);
        return view(node);
    }

    @Transactional
    public int importRows(UUID actorId, LocationImportRequest request, String remoteAddress) {
        Map<String, List<LocationNode>> locationsByLevelAndCode = new java.util.HashMap<>();
        java.util.Set<String> usedParentCodes = new java.util.HashSet<>();
        for (LocationNode location : locations.findAll()) {
            locationsByLevelAndCode.computeIfAbsent(levelCodeKey(location.getLevel(), location.getCode()), ignored -> new ArrayList<>()).add(location);
            usedParentCodes.add(parentCodeKey(location.getParentId(), location.getCode()));
        }
        List<LocationNode> pending = new ArrayList<>(request.locations().size());
        for (LocationImportRequest.Row row : request.locations()) {
            LocationNode parent = resolveParent(row.parentCode(), row.level(), locationsByLevelAndCode);
            UUID parentId = parent == null ? null : parent.getId();
            validateParent(parent, row.level());
            validateOperator(row.regionalOperatorId());
            String uniqueKey = parentCodeKey(parentId, row.code());
            if (!usedParentCodes.add(uniqueKey)) {
                throw new ConflictException("A location with this code already exists under the selected parent.");
            }
            LocationNode node = new LocationNode(parentId, row.name().trim(), row.code().trim(), row.level(), row.regionalOperatorId());
            pending.add(node);
            locationsByLevelAndCode.computeIfAbsent(levelCodeKey(node.getLevel(), node.getCode()), ignored -> new ArrayList<>()).add(node);
        }
        if (!pending.isEmpty()) mongoTemplate.insertAll(pending);
        audits.save(new AdminAuditRecord(actorId, "LOCATIONS_IMPORTED", "LOCATION", "BATCH", null,
                "Imported " + pending.size() + " location rows", remoteAddress));
        return pending.size();
    }

    private void validateParent(LocationNode parent, LocationLevel level) {
        LocationLevel expected = expectedParent(level);
        if (expected == null) {
            if (parent != null) throw new ConflictException("Country level locations cannot have a parent.");
            return;
        }
        if (parent == null) throw new ConflictException("This location level requires a parent location.");
        if (parent.getLevel() != expected) throw new ConflictException("Select a parent at the preceding hierarchy level.");
        if (!parent.isActive()) throw new ConflictException("Select an active parent location.");
    }

    private LocationNode resolveParent(String parentCode, LocationLevel childLevel,
            Map<String, List<LocationNode>> locationsByLevelAndCode) {
        LocationLevel expected = expectedParent(childLevel);
        if (expected == null) {
            if (parentCode != null && !parentCode.isBlank()) throw new ConflictException("Country level locations cannot have a parent.");
            return null;
        }
        if (parentCode == null || parentCode.isBlank()) throw new ConflictException("Each imported location needs its parentCode.");
        List<LocationNode> matches = locationsByLevelAndCode.getOrDefault(levelCodeKey(expected, parentCode.trim()), List.of());
        if (matches.isEmpty()) throw new NotFoundException("Parent location code not found before import row: " + parentCode);
        if (matches.size() > 1) throw new ConflictException("Parent code must uniquely identify a location at the preceding hierarchy level: " + parentCode);
        return matches.getFirst();
    }

    private LocationLevel expectedParent(LocationLevel level) {
        return switch (level) {
            case COUNTRY -> null;
            case DIVISION -> LocationLevel.COUNTRY;
            case DISTRICT -> LocationLevel.DIVISION;
            case UPAZILA_THANA -> LocationLevel.DISTRICT;
            case UNION_WARD -> LocationLevel.UPAZILA_THANA;
            case AREA_LOCALITY -> LocationLevel.UNION_WARD;
        };
    }

    private String levelCodeKey(LocationLevel level, String code) {
        return level.name() + ":" + code.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String parentCodeKey(UUID parentId, String code) {
        return (parentId == null ? "ROOT" : parentId.toString()) + ":" + code.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private void validateParent(UUID parentId, LocationLevel level) {
        LocationLevel expected = switch (level) {
            case COUNTRY -> null;
            case DIVISION -> LocationLevel.COUNTRY;
            case DISTRICT -> LocationLevel.DIVISION;
            case UPAZILA_THANA -> LocationLevel.DISTRICT;
            case UNION_WARD -> LocationLevel.UPAZILA_THANA;
            case AREA_LOCALITY -> LocationLevel.UNION_WARD;
        };
        if (expected == null) {
            if (parentId != null) throw new ConflictException("Country level locations cannot have a parent.");
            return;
        }
        if (parentId == null) throw new ConflictException("This location level requires a parent location.");
        LocationNode parent = requireLocation(parentId);
        if (parent.getLevel() != expected) throw new ConflictException("Select a parent at the preceding hierarchy level.");
        if (!parent.isActive()) throw new ConflictException("Select an active parent location.");
    }

    private void validateOperator(UUID id) {
        if (id != null && users.findById(id).filter(user -> user.getRole() == Role.REGIONAL_OPERATOR).isEmpty()) {
            throw new ConflictException("The assigned account is not a regional operator.");
        }
    }
    private void validateUnique(UUID parentId, String code, UUID exceptId) {
        LocationNode matching = (parentId == null ? locations.findByParentIdIsNullAndCodeIgnoreCase(code.trim())
                : locations.findByParentIdAndCodeIgnoreCase(parentId, code.trim())).orElse(null);
        if (matching != null && !matching.getId().equals(exceptId))
            throw new ConflictException("A location with this code already exists under the selected parent.");
    }
    private LocationNode requireLocation(UUID id) { return locations.findById(id).orElseThrow(() -> new NotFoundException("Location not found.")); }
    private void audit(UUID actorId, String action, LocationNode node, String previous, String next, String remoteAddress) {
        audits.save(new AdminAuditRecord(actorId, action, "LOCATION", node.getId().toString(), previous, next, remoteAddress));
    }
    private String describe(LocationNode node) { return node.getLevel()+" "+node.getCode()+" "+node.getName()+"; active="+node.isActive()+"; operator="+node.getRegionalOperatorId(); }
    private LocationView view(LocationNode node) { return new LocationView(node.getId(), node.getParentId(), node.getName(), node.getCode(), node.getLevel(), node.isActive(), node.getRegionalOperatorId(), node.getCreatedAt(), node.getUpdatedAt()); }
}
