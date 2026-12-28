package com.bashabondhu.dispute.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "dispute_evidence")
@CompoundIndex(name = "ix_dispute_evidence_case_time", def = "{'dispute_id': 1, 'uploaded_at': -1}")
public class DisputeEvidence {
    @Id private UUID id;
    @Field("dispute_id") private UUID disputeId;
    @Field("uploaded_by") private UUID uploadedBy;
    @Field("storage_key") @Indexed(name = "uk_dispute_evidence_storage_key", unique = true) private String storageKey;
    @Field("original_filename") private String originalFilename;
    @Field("content_type") private String contentType;
    @Field("size_bytes") private long sizeBytes;
    @Field("uploaded_at") private Instant uploadedAt;

    protected DisputeEvidence() {}

    public DisputeEvidence(UUID disputeId, UUID uploadedBy, String key, String filename, String type, long size) {
        this.id = UUID.randomUUID();
        this.disputeId = disputeId;
        this.uploadedBy = uploadedBy;
        this.storageKey = key;
        this.originalFilename = filename;
        this.contentType = type;
        this.sizeBytes = size;
        this.uploadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getDisputeId() { return disputeId; }
    public UUID getUploadedBy() { return uploadedBy; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
