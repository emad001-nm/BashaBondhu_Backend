package com.bashabondhu.servicearea.api;

import com.bashabondhu.servicearea.application.ProviderServiceAreaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/provider/service-areas")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderServiceAreaController {
    private final ProviderServiceAreaService serviceAreas;
    public ProviderServiceAreaController(ProviderServiceAreaService serviceAreas) { this.serviceAreas = serviceAreas; }
    @GetMapping public List<ProviderServiceAreaView> mine(@AuthenticationPrincipal UUID providerId) { return serviceAreas.mine(providerId); }
    @PutMapping public List<ProviderServiceAreaView> update(@AuthenticationPrincipal UUID providerId,
            @Valid @RequestBody ProviderServiceAreasRequest request, HttpServletRequest http) {
        return serviceAreas.update(providerId, request, http.getRemoteAddr());
    }
}
