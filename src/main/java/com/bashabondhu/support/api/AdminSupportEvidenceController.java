package com.bashabondhu.support.api;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.provider.application.PrivateS3VerificationStorage;
import com.bashabondhu.support.domain.SupportTicketEvidence;
import com.bashabondhu.support.persistence.SupportTicketEvidenceRepository;
import com.bashabondhu.support.persistence.SupportTicketRepository;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/support/tickets/{ticketId}/evidence")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SUPPORT_MANAGE')")
public class AdminSupportEvidenceController {
    private final SupportTicketRepository tickets;
    private final SupportTicketEvidenceRepository evidence;
    private final PrivateS3VerificationStorage storage;
    private final AdminAuditRepository audits;

    public AdminSupportEvidenceController(SupportTicketRepository tickets, SupportTicketEvidenceRepository evidence,
                                          PrivateS3VerificationStorage storage, AdminAuditRepository audits) {
        this.tickets = tickets; this.evidence = evidence; this.storage = storage; this.audits = audits;
    }

    @GetMapping
    public List<EvidenceView> list(@AuthenticationPrincipal UUID actorId, @PathVariable UUID ticketId,
                                   jakarta.servlet.http.HttpServletRequest http) {
        tickets.findById(ticketId).orElseThrow(() -> new NotFoundException("Support ticket not found."));
        List<SupportTicketEvidence> rows = evidence.findByTicketIdOrderByUploadedAtAsc(ticketId);
        rows.forEach(row -> audits.save(new AdminAuditRecord(actorId, "SUPPORT_EVIDENCE_METADATA_ACCESSED",
                "SUPPORT_EVIDENCE", row.getId().toString(), null, row.getContentType(), http.getRemoteAddr())));
        return rows.stream().map(row -> new EvidenceView(row.getId(), row.getOriginalFilename(),
                row.getContentType(), row.getSizeBytes(), row.getUploadedAt())).toList();
    }

    @GetMapping("/{evidenceId}/preview")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal UUID actorId, @PathVariable UUID ticketId,
                                          @PathVariable UUID evidenceId,
                                          jakarta.servlet.http.HttpServletRequest http) {
        tickets.findById(ticketId).orElseThrow(() -> new NotFoundException("Support ticket not found."));
        SupportTicketEvidence row = evidence.findById(evidenceId).filter(item -> item.getTicketId().equals(ticketId))
                .orElseThrow(() -> new NotFoundException("Support evidence not found."));
        audits.save(new AdminAuditRecord(actorId, "SUPPORT_EVIDENCE_ACCESSED", "SUPPORT_EVIDENCE",
                row.getId().toString(), null, row.getContentType(), http.getRemoteAddr()));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(row.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(row.getOriginalFilename()).build().toString())
                .body(storage.download(row.getStorageKey()));
    }

    public record EvidenceView(UUID id, String filename, String contentType, long sizeBytes,
                               java.time.Instant uploadedAt) {}
}
