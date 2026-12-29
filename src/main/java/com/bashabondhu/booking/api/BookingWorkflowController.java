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
import org.springframework.cache.annotation.CacheEvict;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingWorkflowController {
    private final BookingWorkflowService workflow;
    private final BookingEvidenceService evidence;
    private final com.bashabondhu.booking.application.ProviderJobUpdateService jobUpdates;
    public BookingWorkflowController(BookingWorkflowService workflow,BookingEvidenceService evidence,
            com.bashabondhu.booking.application.ProviderJobUpdateService jobUpdates) {
        this.workflow = workflow; this.evidence=evidence; this.jobUpdates=jobUpdates;
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('CUSTOMER')")
    @CacheEvict(cacheNames = {"admin-overview", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public BookingView create(@AuthenticationPrincipal UUID customerId, @Valid @RequestBody CreateBookingRequest request) {
        return workflow.create(customerId, request);
    }
    @GetMapping("/mine") @PreAuthorize("hasRole('CUSTOMER')")
    public List<BookingView> mine(@AuthenticationPrincipal UUID customerId) { return workflow.customerBookings(customerId); }
    @GetMapping("/{id}/status-history") @PreAuthorize("hasRole('CUSTOMER')")
    public List<BookingStatusHistoryView> customerHistory(@AuthenticationPrincipal UUID customerId, @PathVariable UUID id) {
        return workflow.customerHistory(customerId, id).stream().map(item -> new BookingStatusHistoryView(
                item.getId(), item.getPreviousStatus(), item.getNewStatus(), item.getReason(),
                item.getChangedBy(), item.getSource(), item.getOccurredAt())).toList();
    }
    @GetMapping("/provider/requests") @PreAuthorize("hasRole('PROVIDER')")
    public List<BookingView> requests(@AuthenticationPrincipal UUID providerId) { return workflow.availableRequests(providerId); }
    @PostMapping("/provider/requests/{bookingId}/decline") @PreAuthorize("hasRole('PROVIDER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void declineRequest(@AuthenticationPrincipal UUID providerId, @PathVariable UUID bookingId,
            @Valid @RequestBody ProviderBookingDeclineRequest request, jakarta.servlet.http.HttpServletRequest http) {
        workflow.declineRequest(providerId, bookingId, request, http.getRemoteAddr());
    }
    @GetMapping("/provider/mine") @PreAuthorize("hasRole('PROVIDER')")
    public List<BookingView> providerBookings(@AuthenticationPrincipal UUID providerId) { return workflow.providerRequests(providerId); }
    @GetMapping("/{id}/provider-updates") @PreAuthorize("hasAnyRole('CUSTOMER','PROVIDER','ADMIN')")
    public List<ProviderJobUpdateView> providerUpdates(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id) {
        return jobUpdates.list(actorId, id);
    }
    @PostMapping("/{id}/provider-updates") @PreAuthorize("hasRole('PROVIDER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProviderJobUpdateView addProviderUpdate(@AuthenticationPrincipal UUID providerId, @PathVariable UUID id,
            @Valid @RequestBody ProviderJobUpdateRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return jobUpdates.create(providerId, id, request, http.getRemoteAddr());
    }
    @PatchMapping("/{id}/provider-updates/{updateId}/decision") @PreAuthorize("hasRole('CUSTOMER')")
    public ProviderJobUpdateView decideExtraWork(@AuthenticationPrincipal UUID customerId, @PathVariable UUID id,
            @PathVariable UUID updateId, @Valid @RequestBody ProviderJobUpdateDecisionRequest request,
            jakarta.servlet.http.HttpServletRequest http) {
        return jobUpdates.decide(customerId, id, updateId, request, http.getRemoteAddr());
    }
    @PatchMapping("/{id}/status") @PreAuthorize("hasAnyRole('CUSTOMER','PROVIDER')")
    @CacheEvict(cacheNames = {"admin-overview", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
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
