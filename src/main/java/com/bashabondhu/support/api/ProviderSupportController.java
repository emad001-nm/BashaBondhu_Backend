package com.bashabondhu.support.api;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.support.application.SupportManagementService;
import com.bashabondhu.support.domain.*;
import com.bashabondhu.support.persistence.*;
import com.bashabondhu.provider.application.CloudinaryPrivateStorage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.text.Normalizer;
import java.util.*;

@RestController
@RequestMapping("/api/v1/provider/support/tickets")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderSupportController {
    private final SupportTicketRepository tickets;
    private final SupportTicketHistoryRepository history;
    private final SupportCategoryRepository categories;
    private final SupportPriorityRepository priorities;
    private final SupportManagementService support;
    private final AdminAuditRepository audits;
    private final SupportTicketEvidenceRepository evidence;
    private final CloudinaryPrivateStorage storage;
    private final BookingRepository bookings;

    public ProviderSupportController(SupportTicketRepository tickets, SupportTicketHistoryRepository history,
            SupportCategoryRepository categories, SupportPriorityRepository priorities,
            SupportManagementService support, AdminAuditRepository audits,
            SupportTicketEvidenceRepository evidence, CloudinaryPrivateStorage storage, BookingRepository bookings) {
        this.tickets=tickets;this.history=history;this.categories=categories;this.priorities=priorities;
        this.support=support;this.audits=audits;this.evidence=evidence;this.storage=storage;this.bookings=bookings;
    }

    @GetMapping("/options")
    public Options options() {
        return new Options(categories.findAllByOrderByDisplayOrderAscNameAsc().stream().filter(SupportCategory::isActive)
                .map(item -> new Option(item.getId(),item.getName())).toList(),
                priorities.findAllByOrderBySortOrderAscNameAsc().stream().filter(SupportPriority::isActive)
                        .map(item -> new Option(item.getId(),item.getName())).toList());
    }

    @GetMapping
    public List<SupportDtos.Ticket> mine(@AuthenticationPrincipal UUID providerId) {
        return tickets.findByRequesterIdOrderByCreatedAtDesc(providerId).stream().map(item->support.detail(item.getId())).toList();
    }

    @PostMapping
    public SupportDtos.Ticket create(@AuthenticationPrincipal UUID providerId,@Valid @RequestBody CreateRequest request,
                                     jakarta.servlet.http.HttpServletRequest http) {
        SupportCategory category=categories.findById(request.categoryId()).filter(SupportCategory::isActive)
                .orElseThrow(()->new NotFoundException("Support category not found."));
        SupportPriority priority=priorities.findById(request.priorityId()).filter(SupportPriority::isActive)
                .orElseThrow(()->new NotFoundException("Support priority not found."));
        if(request.bookingId()!=null)bookings.findById(request.bookingId()).filter(item->providerId.equals(item.getProviderId()))
                .orElseThrow(()->new ConflictException("The selected booking is not assigned to this provider."));
        SupportTicket ticket=tickets.save(new SupportTicket("SUP-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT),providerId,
                request.bookingId(),category.getId(),priority.getId(),request.subject(),request.description()));
        history.save(new SupportTicketHistory(ticket.getId(),"CREATED",null,SupportTicketStatus.OPEN.name(),"Provider opened a support ticket.",providerId));
        audits.save(new AdminAuditRecord(providerId,"SUPPORT_TICKET_CREATED","SUPPORT_TICKET",ticket.getId().toString(),null,
                category.getName()+" / "+priority.getName(),http.getRemoteAddr()));
        return support.detail(ticket.getId());
    }

    @PostMapping("/{id}/replies")
    public SupportDtos.Ticket reply(@AuthenticationPrincipal UUID providerId,@PathVariable UUID id,
                                    @Valid @RequestBody ReplyRequest request,jakarta.servlet.http.HttpServletRequest http) {
        SupportTicket ticket=tickets.findById(id).filter(item->item.getRequesterId().equals(providerId))
                .orElseThrow(()->new NotFoundException("Support ticket not found."));
        history.save(new SupportTicketHistory(ticket.getId(),"PROVIDER_REPLY",null,null,request.message().trim(),providerId));
        audits.save(new AdminAuditRecord(providerId,"SUPPORT_TICKET_REPLY","SUPPORT_TICKET",ticket.getId().toString(),null,
                "Provider added a reply.",http.getRemoteAddr()));
        return support.detail(ticket.getId());
    }

    @PostMapping("/{id}/evidence/upload-url")
    public UploadUrl uploadUrl(@AuthenticationPrincipal UUID providerId, @PathVariable UUID id,
                               @Valid @RequestBody EvidenceRequest request,
                               jakarta.servlet.http.HttpServletRequest http) {
        requireOwnedTicket(providerId, id);
        String filename = Normalizer.normalize(request.filename(), Normalizer.Form.NFKC)
                .replaceAll("[/\\\\\\p{Cntrl}]", "_");
        String key = storage.keyWithExtension("support-evidence/" + id + "/" + UUID.randomUUID(), request.contentType());
        SupportTicketEvidence item = evidence.save(new SupportTicketEvidence(id, providerId, key, filename,
                request.contentType(), request.sizeBytes()));
        String url = storage.uploadUrl(key, request.contentType());
        audits.save(new AdminAuditRecord(providerId, "SUPPORT_EVIDENCE_UPLOAD_URL_CREATED", "SUPPORT_EVIDENCE",
                item.getId().toString(), null, request.contentType(), http.getRemoteAddr()));
        return new UploadUrl(item.getId(), url, 3600);
    }

    @GetMapping("/{id}/evidence")
    public List<EvidenceView> evidence(@AuthenticationPrincipal UUID providerId, @PathVariable UUID id) {
        requireOwnedTicket(providerId, id);
        return evidence.findByTicketIdOrderByUploadedAtAsc(id).stream().map(this::view).toList();
    }

    @GetMapping("/{id}/evidence/{evidenceId}/preview")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal UUID providerId, @PathVariable UUID id,
                                          @PathVariable UUID evidenceId,
                                          jakarta.servlet.http.HttpServletRequest http) {
        requireOwnedTicket(providerId, id);
        SupportTicketEvidence item = evidence.findById(evidenceId).filter(row -> row.getTicketId().equals(id))
                .orElseThrow(() -> new NotFoundException("Support evidence not found."));
        audits.save(new AdminAuditRecord(providerId, "SUPPORT_EVIDENCE_ACCESSED", "SUPPORT_EVIDENCE",
                evidenceId.toString(), null, item.getContentType(), http.getRemoteAddr()));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(item.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(item.getOriginalFilename()).build().toString())
                .body(storage.download(item.getStorageKey()));
    }

    private SupportTicket requireOwnedTicket(UUID providerId, UUID ticketId) {
        return tickets.findById(ticketId).filter(item -> item.getRequesterId().equals(providerId))
                .orElseThrow(() -> new NotFoundException("Support ticket not found."));
    }
    private EvidenceView view(SupportTicketEvidence item) {
        return new EvidenceView(item.getId(), item.getOriginalFilename(), item.getContentType(),
                item.getSizeBytes(), item.getUploadedAt());
    }

    public record Option(UUID id,String name){}
    public record Options(List<Option> categories,List<Option> priorities){}
    public record CreateRequest(@NotNull UUID categoryId,@NotNull UUID priorityId,@NotBlank @Size(max=160)String subject,
                                @NotBlank @Size(max=3000)String description,UUID bookingId){}
    public record ReplyRequest(@NotBlank @Size(max=1000)String message){}
    public record EvidenceRequest(@NotBlank @Size(max=240) String filename,
            @NotBlank @jakarta.validation.constraints.Pattern(regexp="image/jpeg|image/png|application/pdf") String contentType,
            @jakarta.validation.constraints.Positive @jakarta.validation.constraints.Max(10485760) long sizeBytes) {}
    public record UploadUrl(UUID evidenceId, String uploadUrl, int expiresInSeconds) {}
    public record EvidenceView(UUID id, String filename, String contentType, long sizeBytes, java.time.Instant uploadedAt) {}
}
