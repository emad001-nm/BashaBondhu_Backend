package com.bashabondhu.support.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "support_ticket_evidence", indexes = @Index(name = "ix_support_evidence_ticket", columnList = "ticket_id,uploaded_at"),
        uniqueConstraints = @UniqueConstraint(name = "uk_support_evidence_storage_key", columnNames = "storage_key"))
public class SupportTicketEvidence {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "ticket_id", nullable = false) private UUID ticketId;
    @Column(name = "uploaded_by", nullable = false) private UUID uploadedBy;
    @Column(name = "storage_key", nullable = false, length = 500) private String storageKey;
    @Column(name = "original_filename", nullable = false, length = 240) private String originalFilename;
    @Column(name = "content_type", nullable = false, length = 100) private String contentType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(name = "uploaded_at", nullable = false, updatable = false) private Instant uploadedAt;

    protected SupportTicketEvidence() {}
    public SupportTicketEvidence(UUID ticketId, UUID uploadedBy, String storageKey, String originalFilename,
                                 String contentType, long sizeBytes) {
        this.ticketId = ticketId; this.uploadedBy = uploadedBy; this.storageKey = storageKey;
        this.originalFilename = originalFilename; this.contentType = contentType; this.sizeBytes = sizeBytes;
    }
    @PrePersist void create() { uploadedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getTicketId() { return ticketId; }
    public UUID getUploadedBy() { return uploadedBy; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
