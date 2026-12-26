package com.bashabondhu.workspace.support_agent;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/support-agent")
@PreAuthorize("hasRole('SUPPORT_AGENT')")
public class SupportAgentOverviewController {
    private final SupportAgentOverviewService service;

    public SupportAgentOverviewController(SupportAgentOverviewService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public SupportAgentOverviewView overview(@AuthenticationPrincipal UUID agentId) {
        return service.overview(agentId);
    }
}
