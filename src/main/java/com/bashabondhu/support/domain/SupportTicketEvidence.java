package com.bashabondhu.support.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "support_ticket_evidence")
@CompoundIndex(name = "ix_support_evidence_ticket", def = "{'ticket_id': 1, 'uploaded_at': 1}")
public class SupportTicketEvidence {
    @Id private UUID id;
    @Field("ticket_id") private UUID ticketId;
    @Field("uploaded_by") private UUID uploadedBy;
    @Field("storage_key") @Indexed(name = "uk_support_evidence_storage_key", unique = true) private String storageKey;
    @Field("original_filename") private String originalFilename;
    @Field("content_type") private String contentType;
    @Field("size_bytes") private long sizeBytes;
    @Field("uploaded_at") private Instant uploadedAt;

    protected SupportTicketEvidence() {}

    public SupportTicketEvidence(UUID ticketId, UUID uploadedBy, String storageKey, String originalFilename,
                                 String contentType, long sizeBytes) {
        this.id = UUID.randomUUID();
        this.ticketId = ticketId;
        this.uploadedBy = uploadedBy;
        this.storageKey = storageKey;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.uploadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTicketId() { return ticketId; }
    public UUID getUploadedBy() { return uploadedBy; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
