package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.PublicProviderService;
import com.bashabondhu.provider.domain.PortfolioReviewStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/providers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProviderPortfolioController {
    private final PublicProviderService providers;

    public AdminProviderPortfolioController(PublicProviderService providers) {
        this.providers = providers;
    }

    @PostMapping("/{providerId}/portfolio/{itemId}/review")
    public void review(@AuthenticationPrincipal UUID actorId,
                       @PathVariable UUID providerId,
                       @PathVariable UUID itemId,
                       @Valid @RequestBody PortfolioReviewRequest request,
                       jakarta.servlet.http.HttpServletRequest http) {
        providers.reviewPortfolioItem(actorId, providerId, itemId, request.status(), request.reason(), http.getRemoteAddr());
    }

    public record PortfolioReviewRequest(@NotNull PortfolioReviewStatus status, @Size(max = 500) String reason) {}
}
