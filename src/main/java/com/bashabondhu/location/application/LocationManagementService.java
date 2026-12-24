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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class LocationManagementService {
    private final LocationRepository locations;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;

    public LocationManagementService(LocationRepository locations, UserAccountRepository users, AdminAuditRepository audits) {
        this.locations = locations; this.users = users; this.audits = audits;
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
        audit(actorId, active ? "LOCATION_ACTIVATED" : "LOCATION_DEACTIVATED", node, before,
                (active ? "ACTIVE" : "INACTIVE") + ": " + reason.trim(), remoteAddress);
        return view(node);
    }

    @Transactional
    public int importRows(UUID actorId, LocationImportRequest request, String remoteAddress) {
        List<LocationNode> pending = new ArrayList<>();
        for (LocationImportRequest.Row row : request.locations()) {
            UUID parentId = resolveParent(row.parentCode(), row.level());
            validateParent(parentId, row.level());
            validateOperator(row.regionalOperatorId());
            validateUnique(parentId, row.code(), null);
            LocationNode node = new LocationNode(parentId, row.name().trim(), row.code().trim(), row.level(), row.regionalOperatorId());
            node = locations.saveAndFlush(node);
            pending.add(node);
        }
        List<LocationNode> saved = locations.saveAll(pending);
        audits.save(new AdminAuditRecord(actorId, "LOCATIONS_IMPORTED", "LOCATION", "BATCH", null,
                "Imported " + saved.size() + " location rows", remoteAddress));
        return saved.size();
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

    private UUID resolveParent(String parentCode, LocationLevel childLevel) {
        if (childLevel == LocationLevel.COUNTRY) return null;
        if (parentCode == null || parentCode.isBlank()) throw new ConflictException("Each imported location needs its parentCode.");
        LocationLevel expected = switch (childLevel) {
            case COUNTRY -> null; case DIVISION -> LocationLevel.COUNTRY; case DISTRICT -> LocationLevel.DIVISION;
            case UPAZILA_THANA -> LocationLevel.DISTRICT; case UNION_WARD -> LocationLevel.UPAZILA_THANA;
            case AREA_LOCALITY -> LocationLevel.UNION_WARD;
        };
        return locations.findAllByOrderByLevelAscNameAsc().stream()
                .filter(location -> location.getLevel() == expected && location.getCode().equalsIgnoreCase(parentCode.trim()))
                .map(LocationNode::getId).findFirst()
                .orElseThrow(() -> new NotFoundException("Parent location code not found before import row: " + parentCode));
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
