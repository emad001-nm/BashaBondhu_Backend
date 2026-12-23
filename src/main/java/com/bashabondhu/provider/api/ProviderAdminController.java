package com.bashabondhu.provider.api;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.provider.application.ProviderManagementService;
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
@RequestMapping("/api/v1/admin/providers")
@PreAuthorize("hasRole('ADMIN')")
public class ProviderAdminController {
    private final ProviderManagementService providers;

    public ProviderAdminController(ProviderManagementService providers) { this.providers = providers; }

    @GetMapping
    public Page<ProviderAccountView> list(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) AccountStatus status,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return providers.list(q, status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/{id}")
    public ProviderAccountView profile(@PathVariable UUID id) { return providers.profile(id); }

    @GetMapping("/{id}/history")
    public Page<ProviderAuditView> history(@PathVariable UUID id,
                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return providers.history(id, PageRequest.of(page, size));
    }

    @PatchMapping("/{id}/status")
    public ProviderAccountView changeStatus(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
                                      @Valid @RequestBody ChangeProviderStatusRequest request,
                                      jakarta.servlet.http.HttpServletRequest httpRequest) {
        return providers.changeStatus(actorId, id, request, httpRequest.getRemoteAddr());
    }
}
