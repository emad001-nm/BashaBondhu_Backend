package com.bashabondhu.payout.api;

import com.bashabondhu.payout.api.PayoutAdminDtos.ProviderRequest;
import com.bashabondhu.payout.api.PayoutAdminDtos.View;
import com.bashabondhu.payout.application.PayoutAdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/provider/payouts")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderPayoutController {
    private final PayoutAdminService payouts;
    public ProviderPayoutController(PayoutAdminService payouts) { this.payouts = payouts; }

    @GetMapping
    public List<View> mine(@AuthenticationPrincipal UUID providerId) {
        return payouts.providerRequests(providerId);
    }

    @PostMapping
    public View request(@AuthenticationPrincipal UUID providerId, @Valid @RequestBody ProviderRequest request,
                        jakarta.servlet.http.HttpServletRequest http) {
        return payouts.requestPayout(providerId, request, http.getRemoteAddr());
    }
}
