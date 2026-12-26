package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.workspace.service_manager.ServiceManagerControlViews.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Validated
@RestController
@RequestMapping("/api/v1/service-manager")
@PreAuthorize("hasRole('SERVICE_MANAGER')")
public class ServiceManagerControlController {
    private final ServiceManagerControlService service;
    public ServiceManagerControlController(ServiceManagerControlService service){this.service=service;}

    @GetMapping("/complaints")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_VIEW')")
    public List<ComplaintRow> complaints(@AuthenticationPrincipal UUID managerId){return service.complaints(managerId);}

    @GetMapping("/complaints/{id}/details")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_VIEW')")
    public com.bashabondhu.dispute.api.DisputeDtos.Detail complaintDetails(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,
            jakarta.servlet.http.HttpServletRequest http){return service.complaintDetails(managerId,id,http.getRemoteAddr());}

    @GetMapping("/complaints/evidence/{evidenceId}/preview")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_VIEW')")
    public ResponseEntity<byte[]> previewComplaintEvidence(@AuthenticationPrincipal UUID managerId,@PathVariable UUID evidenceId,
            jakarta.servlet.http.HttpServletRequest http){var file=service.previewComplaintEvidence(managerId,evidenceId,http.getRemoteAddr());return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\""+file.filename().replaceAll("[\"\\\\\\p{Cntrl}]","_")+"\"").body(file.content());}

    @GetMapping("/complaints/support-agents")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_ASSIGN')")
    public List<SupportAgentOption> supportAgents(@AuthenticationPrincipal UUID managerId){return service.supportAgents(managerId);}

    @PostMapping("/complaints/{id}/assignment")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_ASSIGN')")
    public void assign(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,@Valid @RequestBody AssignRequest request,
            jakarta.servlet.http.HttpServletRequest http){service.assignComplaint(managerId,id,request.handlerId(),request.reason(),http.getRemoteAddr());}

    @PostMapping("/complaints/{id}/notes")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_NOTE')")
    public void note(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,@Valid @RequestBody TextRequest request,
            jakarta.servlet.http.HttpServletRequest http){service.complaintNote(managerId,id,request.text(),http.getRemoteAddr());}

    @PostMapping("/complaints/{id}/escalations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_COMPLAINTS_ESCALATE')")
    public void escalateComplaint(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,@Valid @RequestBody ReasonRequest request,
            jakarta.servlet.http.HttpServletRequest http){service.escalateComplaint(managerId,id,request.reason(),http.getRemoteAddr());}

    @GetMapping("/refunds")
    @PreAuthorize("hasAuthority('PERM_MANAGER_REFUNDS_VIEW')")
    public List<RefundRow> refunds(@AuthenticationPrincipal UUID managerId,jakarta.servlet.http.HttpServletRequest http){return service.refundRequests(managerId,http.getRemoteAddr());}

    @GetMapping("/refunds/evidence/{evidenceId}/preview")
    @PreAuthorize("hasAuthority('PERM_MANAGER_REFUNDS_VIEW')")
    public ResponseEntity<byte[]> previewRefundEvidence(@AuthenticationPrincipal UUID managerId,@PathVariable UUID evidenceId,
            jakarta.servlet.http.HttpServletRequest http){var file=service.previewRefundEvidence(managerId,evidenceId,http.getRemoteAddr());return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\""+file.filename().replaceAll("[\"\\\\\\p{Cntrl}]","_")+"\"").body(file.content());}

    @PostMapping("/refunds/{id}/recommendations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_REFUNDS_RECOMMEND')")
    public void recommendRefund(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,@Valid @RequestBody RefundRecommendation request,
            jakarta.servlet.http.HttpServletRequest http){service.recommendRefund(managerId,id,request.recommendation(),request.reason(),http.getRemoteAddr());}

    @PostMapping("/refunds/{id}/escalations")
    @PreAuthorize("hasAuthority('PERM_MANAGER_REFUNDS_ESCALATE')")
    public void escalateRefund(@AuthenticationPrincipal UUID managerId,@PathVariable UUID id,@Valid @RequestBody ReasonRequest request,
            jakarta.servlet.http.HttpServletRequest http){service.escalateRefund(managerId,id,request.reason(),http.getRemoteAddr());}

    @GetMapping("/provider-performance")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PROVIDER_PERFORMANCE_VIEW')")
    public List<ProviderPerformance> performance(@AuthenticationPrincipal UUID managerId){return service.performance(managerId);}

    @GetMapping("/revenue-reports")
    @PreAuthorize("hasAuthority('PERM_MANAGER_REVENUE_REPORT_VIEW')")
    public RevenueSummary revenue(@AuthenticationPrincipal UUID managerId){return service.revenue(managerId);}

    @GetMapping("/promotions")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PROMOTIONS_VIEW')")
    public List<PromotionRow> promotions(@AuthenticationPrincipal UUID managerId){return service.promotions(managerId);}

    @PostMapping("/promotion-requests")
    @PreAuthorize("hasAuthority('PERM_MANAGER_PROMOTION_REQUEST')")
    public void requestPromotion(@AuthenticationPrincipal UUID managerId,@Valid @RequestBody CampaignRequest request,
            jakarta.servlet.http.HttpServletRequest http){service.requestCampaign(managerId,request,http.getRemoteAddr());}

    public record AssignRequest(@NotNull UUID handlerId,@NotBlank @Size(max=1000) String reason){}
    public record TextRequest(@NotBlank @Size(max=2000) String text){}
    public record ReasonRequest(@NotBlank @Size(max=1000) String reason){}
    public record RefundRecommendation(@NotBlank String recommendation,@NotBlank @Size(max=1000) String reason){
        public RefundRecommendation{if(!"APPROVE".equals(recommendation)&&!"REJECT".equals(recommendation))throw new IllegalArgumentException("Recommendation must be APPROVE or REJECT.");}
    }
    public record CampaignRequest(@NotBlank @Size(max=120) String title,@NotBlank @Size(max=1000) String details,
            @Size(max=100) List<UUID> serviceIds,@Size(max=100) List<UUID> locationIds,
            @NotNull LocalDate requestedStart,@NotNull LocalDate requestedEnd,@NotBlank @Size(max=1000) String reason){}
}
