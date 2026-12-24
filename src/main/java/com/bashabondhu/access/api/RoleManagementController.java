package com.bashabondhu.access.api;

import com.bashabondhu.access.api.RoleManagementDtos.*;
import com.bashabondhu.access.application.RoleManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@Validated @RestController @RequestMapping("/api/v1/admin/access") @PreAuthorize("hasRole('ADMIN')")
public class RoleManagementController {
    private final RoleManagementService service;
    public RoleManagementController(RoleManagementService service) { this.service = service; }
    @GetMapping("/roles") public List<RoleView> roles() { return service.list(); }
    @GetMapping("/permissions") public List<PermissionView> permissions() { return service.permissions(); }
    @GetMapping("/roles/{id}/history") public Page<com.bashabondhu.admin.api.AdminAuditView> history(@PathVariable UUID id, @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) { return service.history(id, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt"))); }
    @PostMapping("/roles") public RoleView create(@AuthenticationPrincipal UUID actor, @Valid @RequestBody SaveRoleRequest request, jakarta.servlet.http.HttpServletRequest http) { return service.create(actor, request, http.getRemoteAddr()); }
    @PutMapping("/roles/{id}") public RoleView update(@AuthenticationPrincipal UUID actor, @PathVariable UUID id, @Valid @RequestBody SaveRoleRequest request, jakarta.servlet.http.HttpServletRequest http) { return service.update(actor, id, request, http.getRemoteAddr()); }
    @DeleteMapping("/roles/{id}") public void delete(@AuthenticationPrincipal UUID actor, @PathVariable UUID id, @RequestParam @NotBlank @Size(max = 500) String reason, jakarta.servlet.http.HttpServletRequest http) { service.delete(actor, id, reason, http.getRemoteAddr()); }
    @GetMapping("/users/{userId}/roles") public UserRoleView userRoles(@PathVariable UUID userId) { return service.userRoles(userId); }
    @PutMapping("/users/{userId}/roles") public UserRoleView assign(@AuthenticationPrincipal UUID actor, @PathVariable UUID userId, @Valid @RequestBody AssignmentRequest request, jakarta.servlet.http.HttpServletRequest http) { return service.assign(actor, userId, request, http.getRemoteAddr()); }
}
