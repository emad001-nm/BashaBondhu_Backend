package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "booking_evidence")
@CompoundIndex(name = "ix_booking_evidence_booking_stage", def = "{'booking_id': 1, 'stage': 1, 'uploaded_at': 1}")
public class BookingEvidence {
    @Id
    private UUID id;
    @Field("booking_id")
    private UUID bookingId;
    @Field("uploaded_by")
    private UUID uploadedBy;
    private BookingEvidenceStage stage;
    @Field("storage_key")
    @Indexed(name = "uk_booking_evidence_key", unique = true)
    private String storageKey;
    @Field("original_filename")
    private String originalFilename;
    @Field("content_type")
    private String contentType;
    @Field("size_bytes")
    private long sizeBytes;
    @Field("uploaded_at")
    private Instant uploadedAt;

    protected BookingEvidence() {}
    public BookingEvidence(UUID bookingId, UUID uploadedBy, BookingEvidenceStage stage, String storageKey,
                           String originalFilename, String contentType, long sizeBytes) {
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.uploadedBy = uploadedBy;
        this.stage = stage;
        this.storageKey = storageKey;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.uploadedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getUploadedBy() { return uploadedBy; }
    public BookingEvidenceStage getStage() { return stage; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
