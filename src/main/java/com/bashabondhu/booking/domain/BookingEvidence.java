package com.bashabondhu.booking.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="booking_evidence", indexes=@Index(name="ix_booking_evidence_booking_stage", columnList="booking_id,stage,uploaded_at"), uniqueConstraints=@UniqueConstraint(name="uk_booking_evidence_key",columnNames="storage_key"))
public class BookingEvidence {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="booking_id",nullable=false) private UUID bookingId;
    @Column(name="uploaded_by",nullable=false) private UUID uploadedBy;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private BookingEvidenceStage stage;
    @Column(name="storage_key",nullable=false,length=500) private String storageKey;
    @Column(name="original_filename",nullable=false,length=240) private String originalFilename;
    @Column(name="content_type",nullable=false,length=100) private String contentType;
    @Column(name="size_bytes",nullable=false) private long sizeBytes;
    @Column(name="uploaded_at",nullable=false,updatable=false) private Instant uploadedAt;
    protected BookingEvidence() {}
    public BookingEvidence(UUID bookingId,UUID uploadedBy,BookingEvidenceStage stage,String storageKey,String originalFilename,String contentType,long sizeBytes){this.bookingId=bookingId;this.uploadedBy=uploadedBy;this.stage=stage;this.storageKey=storageKey;this.originalFilename=originalFilename;this.contentType=contentType;this.sizeBytes=sizeBytes;}
    @PrePersist void create(){uploadedAt=Instant.now();}
    public UUID getId(){return id;} public UUID getBookingId(){return bookingId;} public UUID getUploadedBy(){return uploadedBy;} public BookingEvidenceStage getStage(){return stage;} public String getStorageKey(){return storageKey;} public String getOriginalFilename(){return originalFilename;} public String getContentType(){return contentType;} public long getSizeBytes(){return sizeBytes;} public Instant getUploadedAt(){return uploadedAt;}
}
