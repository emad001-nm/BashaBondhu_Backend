package com.bashabondhu.workspace.regional_operator;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/regional-operator")
@PreAuthorize("hasRole('REGIONAL_OPERATOR')")
public class RegionalOperatorOverviewController {
    private final RegionalOperatorOverviewService service;
    public RegionalOperatorOverviewController(RegionalOperatorOverviewService service){this.service=service;}
    @GetMapping("/overview")
    public RegionalOperatorOverviewView overview(@AuthenticationPrincipal UUID operatorId){return service.overview(operatorId);}
}
