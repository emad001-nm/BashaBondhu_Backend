package com.bashabondhu.admin.api;

import com.bashabondhu.admin.application.AdminService;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService admin;

    public AdminController(AdminService admin) { this.admin = admin; }

    @GetMapping("/overview")
    public AdminOverviewView overview() { return admin.overview(); }

    @GetMapping("/users")
    public Page<AdminUserView> users(@RequestParam(required = false) String q,
                                     @RequestParam(required = false) Role role,
                                     @RequestParam(required = false) AccountStatus status,
                                     @RequestParam(defaultValue = "0") @Min(0) int page,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return admin.users(q, role, status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/users/{id}")
    public AdminUserView user(@PathVariable UUID id) { return admin.user(id); }

    @GetMapping("/users/{id}/history")
    public Page<AdminAuditView> userHistory(@PathVariable UUID id,
                                            @RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return admin.userHistory(id, PageRequest.of(page, size));
    }

    @PatchMapping("/users/{id}/status")
    public AdminUserView changeStatus(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                                      @Valid @RequestBody ChangeAccountStatusRequest request,
                                      jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.changeStatus(actorId, id, request, httpRequest.getRemoteAddr());
    }

    @PatchMapping("/users/{id}/access")
    public AdminUserView changeAccess(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                                      @Valid @RequestBody ChangeAccountAccessRequest request,
                                      jakarta.servlet.http.HttpServletRequest httpRequest) {
        return admin.changeAccess(actorId, id, request, httpRequest.getRemoteAddr());
    }

    @GetMapping("/audit-logs")
    public Page<AdminAuditView> auditLogs(@RequestParam(required = false) UUID actorId,
                                          @RequestParam(required = false) String entityType,
                                          @RequestParam(defaultValue = "0") @Min(0) int page,
                                          @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return admin.auditLog(actorId, entityType,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")));
    }
}
