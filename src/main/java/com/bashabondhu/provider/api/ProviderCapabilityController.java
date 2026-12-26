package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.ProviderCapabilityService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/provider/capabilities")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderCapabilityController {
    private final ProviderCapabilityService capabilities;
    public ProviderCapabilityController(ProviderCapabilityService capabilities) { this.capabilities = capabilities; }
    @GetMapping public List<ProviderCapabilityView> mine(@AuthenticationPrincipal UUID providerId) { return capabilities.mine(providerId); }
    @PutMapping("/{serviceId}") public ProviderCapabilityView submit(@AuthenticationPrincipal UUID providerId,
            @PathVariable UUID serviceId, @Valid @RequestBody ProviderCapabilityRequest request) {
        return capabilities.submit(providerId, serviceId, request);
    }
}
