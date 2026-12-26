package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.catalog.domain.PricingAdjustmentMode;
import com.bashabondhu.quotation.domain.QuotationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.bashabondhu.workspace.service_manager.ServiceManagerInsightsViews.*;

@Validated
@RestController
@RequestMapping("/api/v1/service-manager")
@PreAuthorize("hasRole('SERVICE_MANAGER')")
public class ServiceManagerInsightsController {
    private final ServiceManagerInsightsService service;
    public ServiceManagerInsightsController(ServiceManagerInsightsService service){this.service=service;}

    @GetMapping("/pricing/history")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PRICING_VIEW')")
    public List<PriceRow> pricing(@AuthenticationPrincipal UUID managerId){return service.priceHistory(managerId);}

    @GetMapping("/pricing/options")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PRICING_VIEW')")
    public PriceOptions pricingOptions(@AuthenticationPrincipal UUID managerId){return service.priceOptions(managerId);}

    @PostMapping("/pricing/suggestions")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PRICING_SUGGEST')")
    public void suggestPrice(@AuthenticationPrincipal UUID managerId,@Valid @RequestBody PriceRequest request,jakarta.servlet.http.HttpServletRequest http){service.suggestRegionalPrice(managerId,request.toDomain(),http.getRemoteAddr());}

    @PostMapping("/pricing/adjustments")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PRICING_ADJUST')")
    public PriceRow adjustPrice(@AuthenticationPrincipal UUID managerId,@Valid @RequestBody PriceRequest request,jakarta.servlet.http.HttpServletRequest http){return service.applyRegionalPrice(managerId,request.toDomain(),http.getRemoteAddr());}

    @GetMapping("/quotations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_QUOTATIONS_MONITOR')")
    public Page<QuotationRow> quotations(@AuthenticationPrincipal UUID managerId,@RequestParam(required=false) String q,
            @RequestParam(required=false) Boolean unusual,@RequestParam(required=false) Boolean delayed,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        if(page<0||size<1||size>100)throw new IllegalArgumentException("Page must be 0 or greater and size must be between 1 and 100.");
        return service.quotationMonitoring(managerId,q,unusual,delayed,PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"createdAt")));
    }

    @PostMapping("/quotations/{id}/escalations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_QUOTATION_ESCALATE')")
    public void escalateQuotation(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,@Valid @RequestBody ReasonRequest request,jakarta.servlet.http.HttpServletRequest http){service.escalateQuotation(managerId,id,request.reason(),http.getRemoteAddr());}

    @GetMapping("/service-areas")
    @PreAuthorize("hasAuthority('PERM_MANAGER_SERVICE_AREAS_VIEW')")
    public List<ServiceAreaRow> serviceAreas(@AuthenticationPrincipal UUID managerId){return service.serviceAreas(managerId);}

    @PostMapping("/service-areas/{locationId}/expansion-recommendations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_SERVICE_AREA_EXPANSION_RECOMMEND')")
    public void recommendExpansion(@AuthenticationPrincipal UUID managerId,@PathVariable UUID locationId,@Valid @RequestBody ReasonRequest request,jakarta.servlet.http.HttpServletRequest http){service.recommendExpansion(managerId,locationId,request.reason(),http.getRemoteAddr());}

    @GetMapping("/schedules")
    @PreAuthorize("hasAuthority('PERM_MANAGER_SCHEDULE_VIEW')")
    public List<ProviderSchedule> schedules(@AuthenticationPrincipal UUID managerId){return service.schedules(managerId);}

    @PostMapping("/schedules/providers/{providerId}/missed-appointment-escalations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_MISSED_APPOINTMENT_ESCALATE')")
    public void escalateMissedAppointments(@AuthenticationPrincipal UUID managerId,@PathVariable UUID providerId,@Valid @RequestBody ReasonRequest request,jakarta.servlet.http.HttpServletRequest http){service.escalateMissedAppointments(managerId,providerId,request.reason(),http.getRemoteAddr());}

    public record PriceRequest(@NotNull UUID serviceId,@NotNull UUID locationId,@NotNull PricingAdjustmentMode mode,
            @NotNull @Digits(integer=8,fraction=2) BigDecimal value,@NotNull LocalDate effectiveFrom,
            @NotBlank @Size(max=500) String reason){RegionalPriceRequest toDomain(){return new RegionalPriceRequest(serviceId,locationId,mode,value,effectiveFrom,reason);}}
    public record ReasonRequest(@NotBlank @Size(max=1000) String reason){}
}
