package com.bashabondhu.workspace.regional_operator;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/regional-operator")
@PreAuthorize("hasRole('REGIONAL_OPERATOR')")
public class RegionalOperatorOperationsController {
    private final RegionalOperatorOperationsService service;
    public RegionalOperatorOperationsController(RegionalOperatorOperationsService service){this.service=service;}
    @GetMapping("/locations") public List<RegionalOperatorOperationsView.LocationRow> locations(@AuthenticationPrincipal UUID actor){return service.locations(actor);}
    @GetMapping("/bookings") public List<RegionalOperatorOperationsView.BookingRow> bookings(@AuthenticationPrincipal UUID actor,@RequestParam(required=false) UUID districtId,@RequestParam(required=false) UUID serviceId,@RequestParam(required=false) String status,@RequestParam(defaultValue="false") boolean delayed){return service.bookings(actor,districtId,serviceId,status,delayed);}
    @GetMapping("/providers") public List<RegionalOperatorOperationsView.ProviderRow> providers(@AuthenticationPrincipal UUID actor){return service.providers(actor);}
    @GetMapping("/coverage") public List<RegionalOperatorOperationsView.CoverageRow> coverage(@AuthenticationPrincipal UUID actor){return service.coverage(actor);}
    @PostMapping("/coverage/requests") public void requestCoverage(@AuthenticationPrincipal UUID actor,@Valid @RequestBody CoverageRequest request){service.requestCoverage(actor,new RegionalOperatorOperationsView.CoverageRequest(request.locationId(),request.reason()));}
    @GetMapping("/demand") public RegionalOperatorOperationsView.DemandView demand(@AuthenticationPrincipal UUID actor){return service.demand(actor);}
    @GetMapping("/complaints") public List<RegionalOperatorOperationsView.ComplaintRow> complaints(@AuthenticationPrincipal UUID actor){return service.complaints(actor);}
    @PostMapping("/complaints/{id}/assign") public void assign(@AuthenticationPrincipal UUID actor,@PathVariable UUID id){service.assignComplaint(actor,id);}
    @PostMapping("/complaints/{id}/escalate") public void escalate(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody ReasonRequest request){service.escalateComplaint(actor,id,request.reason());}
    @GetMapping("/reports") public RegionalOperatorOperationsView.ReportsView reports(@AuthenticationPrincipal UUID actor){return service.reports(actor);}
    public record CoverageRequest(@NotNull UUID locationId,@NotBlank @Size(min=12,max=1000) String reason){}
    public record ReasonRequest(@NotBlank @Size(min=10,max=1000) String reason){}
}
