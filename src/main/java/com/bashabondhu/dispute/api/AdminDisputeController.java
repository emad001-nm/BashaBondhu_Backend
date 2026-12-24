package com.bashabondhu.dispute.api;

import com.bashabondhu.dispute.application.DisputeManagementService;
import com.bashabondhu.dispute.application.DisputeManagementService.EvidencePreview;
import com.bashabondhu.dispute.api.DisputeDtos.*;
import com.bashabondhu.dispute.domain.*;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.UUID;
import org.springframework.data.domain.*;import org.springframework.http.*;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;

@Validated @RestController @RequestMapping("/api/v1/admin/disputes") @PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_DISPUTE_VIEW','PERM_DISPUTE_MANAGE')")
public class AdminDisputeController {
 private final DisputeManagementService disputes;public AdminDisputeController(DisputeManagementService disputes){this.disputes=disputes;}
 @GetMapping("/summary") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_VIEW')") public Summary summary(){return disputes.summary();}
 @GetMapping @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_VIEW')") public Page<View> list(@RequestParam(required=false)String query,@RequestParam(required=false)DisputeStatus status,@RequestParam(required=false)DisputeKind kind,@RequestParam(defaultValue="0")@Min(0)int page,@RequestParam(defaultValue="20")@Min(1)@Max(100)int size){return disputes.list(query,status,kind,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"))));}
 @GetMapping("/{id}") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_VIEW')") public Detail detail(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,jakarta.servlet.http.HttpServletRequest http){return disputes.detail(actor,id,http.getRemoteAddr());}
 @PatchMapping("/{id}/handler") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_MANAGE')") public View assign(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody AssignHandler request,jakarta.servlet.http.HttpServletRequest http){return disputes.assign(actor,id,request,http.getRemoteAddr());}
 @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_MANAGE')") public View status(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody StatusChange request,jakarta.servlet.http.HttpServletRequest http){return disputes.changeStatus(actor,id,request,http.getRemoteAddr());}
 @PatchMapping("/{id}/decision") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_MANAGE')") public View decision(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody FinalDecision request,jakarta.servlet.http.HttpServletRequest http){return disputes.decide(actor,id,request,http.getRemoteAddr());}
 @GetMapping("/evidence/{evidenceId}/preview") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_DISPUTE_VIEW')") public ResponseEntity<byte[]> preview(@AuthenticationPrincipal UUID actor,@PathVariable UUID evidenceId,jakarta.servlet.http.HttpServletRequest http){EvidencePreview file=disputes.previewEvidence(actor,evidenceId,http.getRemoteAddr());return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\""+file.filename().replaceAll("[\"\\\\\\p{Cntrl}]","_")+"\"").body(file.content());}
}
