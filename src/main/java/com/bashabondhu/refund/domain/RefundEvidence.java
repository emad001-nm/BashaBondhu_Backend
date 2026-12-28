package com.bashabondhu.refund.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "refund_evidence")
@CompoundIndex(name = "ix_refund_evidence_request", def = "{'refund_id': 1, 'uploaded_at': -1}")
public class RefundEvidence {
    @Id private UUID id;
    @Field("refund_id") private UUID refundId;
    @Field("storage_key") @Indexed(name = "uk_refund_evidence_key", unique = true) private String storageKey;
    @Field("original_filename") private String originalFilename;
    @Field("content_type") private String contentType;
    @Field("uploaded_by") private UUID uploadedBy;
    @Field("uploaded_at") private Instant uploadedAt;

    protected RefundEvidence() {}

    public RefundEvidence(UUID refundId, String storageKey, String filename, String type, UUID uploadedBy) {
        this.id = UUID.randomUUID();
        this.refundId = refundId;
        this.storageKey = storageKey;
        this.originalFilename = filename;
        this.contentType = type;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getRefundId() { return refundId; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public UUID getUploadedBy() { return uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
}
