package com.bashabondhu.access.application;

import com.bashabondhu.access.api.RoleManagementDtos.*;
import com.bashabondhu.access.domain.*;
import com.bashabondhu.access.persistence.*;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.api.AdminAuditView;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.security.AuthAuthorityCache;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class RoleManagementService {
    private final AccessRoleRepository roles;
    private final UserAccessRoleRepository assignments;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final AuthAuthorityCache authorityCache;
    public RoleManagementService(AccessRoleRepository roles, UserAccessRoleRepository assignments,
                                 UserAccountRepository users, AdminAuditRepository audits,
                                 AuthAuthorityCache authorityCache) {
        this.roles = roles; this.assignments = assignments; this.users = users; this.audits = audits;
        this.authorityCache = authorityCache;
    }

    public List<RoleView> list() { return roles.findAll().stream().sorted(Comparator.comparing(AccessRole::getName, String.CASE_INSENSITIVE_ORDER)).map(this::view).toList(); }
    public List<PermissionView> permissions() { return Arrays.stream(AccessPermission.values()).map(this::permissionView).toList(); }
    public Page<AdminAuditView> history(UUID roleId, Pageable pageable) {
        if (!roles.existsById(roleId)) throw new NotFoundException("Role not found.");
        return audits.findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc("ACCESS_ROLE", roleId.toString(), pageable)
                .map(record -> new AdminAuditView(record.getId(), record.getActorId(), record.getActorRole(), record.getActionType(),
                        record.getEntityType(), record.getEntityId(), record.getPreviousValue(), record.getNewValue(),
                        record.getRemoteAddress(), record.getUserAgent(), record.getOccurredAt()));
    }

    @Transactional public RoleView create(UUID actor, SaveRoleRequest request, String remoteAddress) {
        String name = normalize(request.name());
        if (roles.existsByNameIgnoreCase(name)) throw new ConflictException("A role with this name already exists.");
        AccessRole role = roles.save(new AccessRole(name, request.description(), request.permissions()));
        audit(actor, "ROLE_CREATED", "ACCESS_ROLE", role.getId().toString(), null, describe(role, request.reason()), remoteAddress);
        return view(role);
    }

    @Transactional public RoleView update(UUID actor, UUID id, SaveRoleRequest request, String remoteAddress) {
        AccessRole role = roles.findById(id).orElseThrow(() -> new NotFoundException("Role not found."));
        String name = normalize(request.name());
        if (roles.existsByNameIgnoreCaseAndIdNot(name, id)) throw new ConflictException("A role with this name already exists.");
        String before = describe(role, null);
        role.update(name, request.description(), request.permissions());
        roles.save(role);
        authorityCache.clear();
        audit(actor, "ROLE_UPDATED", "ACCESS_ROLE", id.toString(), before, describe(role, request.reason()), remoteAddress);
        return view(role);
    }

    @Transactional public void delete(UUID actor, UUID id, String reason, String remoteAddress) {
        AccessRole role = roles.findById(id).orElseThrow(() -> new NotFoundException("Role not found."));
        if (assignments.existsByRoleId(id)) throw new ConflictException("Remove this role from assigned users before deleting it.");
        String before = describe(role, null);
        roles.delete(role);
        audit(actor, "ROLE_DELETED", "ACCESS_ROLE", id.toString(), before, "deleted; reason=" + reason.trim(), remoteAddress);
    }

    public UserRoleView userRoles(UUID userId) {
        if (!users.existsById(userId)) throw new NotFoundException("User not found.");
        List<UserAccessRole> assigned = assignments.findByUserIdOrderByAssignedAtDesc(userId);
        Map<UUID, AccessRole> roleMap = new HashMap<>();
        if (!assigned.isEmpty()) {
            List<UUID> roleIds = assigned.stream().map(UserAccessRole::getRoleId).distinct().toList();
            roles.findAllById(roleIds).forEach(r -> roleMap.put(r.getId(), r));
        }
        List<AssignmentView> views = assigned.stream()
                .map(a -> {
                    AccessRole r = roleMap.get(a.getRoleId());
                    if (r == null) return null;
                    return new AssignmentView(r.getId(), r.getName(), r.getPermissions(), a.getAssignedAt(), a.getAssignedBy());
                })
                .filter(Objects::nonNull)
                .toList();
        return new UserRoleView(userId, views);
    }

    @Transactional public UserRoleView assign(UUID actor, UUID userId, AssignmentRequest request, String remoteAddress) {
        if (!users.existsById(userId)) throw new NotFoundException("User not found.");
        AccessRole role = roles.findById(request.roleId()).orElseThrow(() -> new NotFoundException("Role not found."));
        boolean alreadyAssigned = assignments.existsByUserIdAndRoleId(userId, role.getId());
        if (request.assigned() && !alreadyAssigned) {
            assignments.save(new UserAccessRole(userId, role.getId(), actor));
        } else if (!request.assigned() && alreadyAssigned) {
            assignments.deleteByUserIdAndRoleId(userId, role.getId());
        }
        String action = request.assigned() ? "ROLE_ASSIGNED_TO_USER" : "ROLE_REVOKED_FROM_USER";
        authorityCache.evict(userId);
        audit(actor, action, "USER_ACCESS_ROLE", userId.toString(), alreadyAssigned ? role.getName() : "unassigned",
                (request.assigned() ? role.getName() : "unassigned") + "; reason=" + request.reason().trim(), remoteAddress);
        return userRoles(userId);
    }

    private RoleView view(AccessRole role) { return new RoleView(role.getId(), role.getName(), role.getDescription(), role.getPermissions(), assignments.countByRoleId(role.getId()), role.getCreatedAt(), role.getUpdatedAt()); }
    private PermissionView permissionView(AccessPermission permission) {
        String group = switch (permission) {
            case USER_VIEW, USER_UPDATE, CUSTOMER_VIEW -> "People";
            case PROVIDER_VIEW, PROVIDER_MANAGE, PROVIDER_VERIFY -> "Providers";
            case BOOKING_VIEW, BOOKING_MANAGE, QUOTATION_VIEW, QUOTATION_MANAGE -> "Bookings";
            case SERVICE_VIEW, SERVICE_CREATE, SERVICE_UPDATE, PRICE_UPDATE, SERVICE_AREA_MANAGE -> "Marketplace";
            case PAYMENT_VIEW, PAYMENT_RECONCILE, REFUND_VIEW, REFUND_APPROVE, PAYOUT_VIEW, PAYOUT_APPROVE, COMMISSION_MANAGE -> "Finance";
            case REVIEW_MANAGE, DISPUTE_VIEW, DISPUTE_MANAGE, WARRANTY_MANAGE, PROMOTION_MANAGE -> "Customer experience";
            case NOTIFICATION_MANAGE, SUPPORT_MANAGE -> "Support";
            case REPORT_VIEW, AUDIT_VIEW -> "Reporting";
            case LOCATION_MANAGE -> "Locations";
            case SYSTEM_SETTINGS_MANAGE -> "Platform";
        };
        return new PermissionView(permission, group, permission.name().replace('_', ' ').toLowerCase(Locale.ROOT));
    }
    private String describe(AccessRole role, String reason) { return "name=" + role.getName() + "; permissions=" + role.getPermissions().stream().map(Enum::name).sorted().toList() + (reason == null ? "" : "; reason=" + reason.trim()); }
    private String normalize(String value) { return value.trim().replaceAll("\\s+", " "); }
    private void audit(UUID actor, String action, String entity, String id, String before, String after, String remoteAddress) { audits.save(new AdminAuditRecord(actor, action, entity, id, before, after, remoteAddress)); }
}
