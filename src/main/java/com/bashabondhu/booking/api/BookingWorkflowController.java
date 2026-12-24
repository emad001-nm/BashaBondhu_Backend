package com.bashabondhu.booking.api;

import com.bashabondhu.booking.application.BookingWorkflowService;
import com.bashabondhu.booking.application.BookingEvidenceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingWorkflowController {
    private final BookingWorkflowService workflow;
    private final BookingEvidenceService evidence;
    public BookingWorkflowController(BookingWorkflowService workflow,BookingEvidenceService evidence) { this.workflow = workflow; this.evidence=evidence; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('CUSTOMER')")
    public BookingView create(@AuthenticationPrincipal UUID customerId, @Valid @RequestBody CreateBookingRequest request) {
        return workflow.create(customerId, request);
    }
    @GetMapping("/mine") @PreAuthorize("hasRole('CUSTOMER')")
    public List<BookingView> mine(@AuthenticationPrincipal UUID customerId) { return workflow.customerBookings(customerId); }
    @GetMapping("/provider/requests") @PreAuthorize("hasRole('PROVIDER')")
    public List<BookingView> requests(@AuthenticationPrincipal UUID providerId) { return workflow.availableRequests(providerId); }
    @GetMapping("/provider/mine") @PreAuthorize("hasRole('PROVIDER')")
    public List<BookingView> providerBookings(@AuthenticationPrincipal UUID providerId) { return workflow.providerRequests(providerId); }
    @PatchMapping("/{id}/status") @PreAuthorize("hasAnyRole('CUSTOMER','PROVIDER')")
    public BookingView transition(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            @Valid @RequestBody BookingTransitionRequest request) {
        return workflow.transition(actorId, id, request);
    }
    @PostMapping("/{id}/evidence/upload-url") @PreAuthorize("hasRole('PROVIDER')")
    public BookingEvidenceService.UploadUrl evidenceUploadUrl(@AuthenticationPrincipal UUID providerId,@PathVariable UUID id,
            @Valid @RequestBody BookingEvidenceRequest request,jakarta.servlet.http.HttpServletRequest http){
        return evidence.initiate(providerId,id,request,http.getRemoteAddr());
    }
    @GetMapping("/{id}/evidence") @PreAuthorize("hasAnyRole('CUSTOMER','PROVIDER','ADMIN')")
    public List<BookingEvidenceView> evidence(@AuthenticationPrincipal UUID actorId,@PathVariable UUID id){return evidence.list(actorId,id);}
    @GetMapping("/evidence/{evidenceId}/preview") @PreAuthorize("hasAnyRole('CUSTOMER','PROVIDER','ADMIN')")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal UUID actorId,@PathVariable UUID evidenceId,jakarta.servlet.http.HttpServletRequest http){
        var file=evidence.preview(actorId,evidenceId,http.getRemoteAddr());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.inline().filename(file.filename()).build().toString()).body(file.content());
    }
}
