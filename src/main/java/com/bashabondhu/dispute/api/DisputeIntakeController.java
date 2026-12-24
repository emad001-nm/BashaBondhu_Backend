package com.bashabondhu.dispute.api;

import com.bashabondhu.dispute.application.DisputeManagementService;import com.bashabondhu.dispute.api.DisputeDtos.*;import jakarta.validation.Valid;import java.util.UUID;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
@Validated @RestController @RequestMapping("/api/v1/disputes") @PreAuthorize("hasAnyRole('CUSTOMER','PROVIDER')")
public class DisputeIntakeController {
 private final DisputeManagementService disputes;public DisputeIntakeController(DisputeManagementService disputes){this.disputes=disputes;}
 @PostMapping public View open(@AuthenticationPrincipal UUID actor,@Valid@RequestBody CreateCase request,jakarta.servlet.http.HttpServletRequest http){return disputes.createCase(actor,request,http.getRemoteAddr());}
 @PostMapping("/{id}/evidence/upload-url")public UploadUrl uploadUrl(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody EvidenceUpload request,jakarta.servlet.http.HttpServletRequest http){return disputes.initiateEvidence(actor,id,request,http.getRemoteAddr());}
}
