package com.bashabondhu.admin.api;

import com.bashabondhu.admin.application.ManagerManagementService;
import com.bashabondhu.auth.domain.AccountStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/managers")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_USER_UPDATE')")
public class ManagerManagementController {
    private final ManagerManagementService managers;

    public ManagerManagementController(ManagerManagementService managers) { this.managers = managers; }

    @GetMapping
    public Page<ManagerView> list(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) AccountStatus status,
                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return managers.list(q, status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/options")
    public ManagerOptionsView options() { return managers.options(); }

    @PostMapping
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public ManagerView create(@AuthenticationPrincipal UUID actorId, @Valid @RequestBody CreateManagerRequest request,
                              jakarta.servlet.http.HttpServletRequest httpRequest) {
        return managers.create(actorId, request, httpRequest.getRemoteAddr());
    }

    @PutMapping("/{id}")
    public ManagerView update(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                              @Valid @RequestBody UpdateManagerAssignmentsRequest request,
                              jakarta.servlet.http.HttpServletRequest httpRequest) {
        return managers.updateAssignments(actorId, id, request, httpRequest.getRemoteAddr());
    }
}
