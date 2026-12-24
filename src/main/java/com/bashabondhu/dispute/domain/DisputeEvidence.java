package com.bashabondhu.dispute.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="dispute_evidence",indexes=@Index(name="ix_dispute_evidence_case_time",columnList="dispute_id,uploaded_at"),uniqueConstraints=@UniqueConstraint(name="uk_dispute_evidence_storage_key",columnNames="storage_key"))
public class DisputeEvidence {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="dispute_id",nullable=false) private UUID disputeId;
 @Column(name="uploaded_by",nullable=false) private UUID uploadedBy;
 @Column(name="storage_key",nullable=false,length=500) private String storageKey;
 @Column(name="original_filename",nullable=false,length=180) private String originalFilename;
 @Column(name="content_type",nullable=false,length=100) private String contentType;
 @Column(name="size_bytes",nullable=false) private long sizeBytes;
 @Column(name="uploaded_at",nullable=false,updatable=false) private Instant uploadedAt;
 protected DisputeEvidence(){}
 public DisputeEvidence(UUID disputeId,UUID uploadedBy,String key,String filename,String type,long size){this.disputeId=disputeId;this.uploadedBy=uploadedBy;storageKey=key;originalFilename=filename;contentType=type;sizeBytes=size;uploadedAt=Instant.now();}
 public UUID getId(){return id;}public UUID getDisputeId(){return disputeId;}public UUID getUploadedBy(){return uploadedBy;}public String getStorageKey(){return storageKey;}public String getOriginalFilename(){return originalFilename;}public String getContentType(){return contentType;}public long getSizeBytes(){return sizeBytes;}public Instant getUploadedAt(){return uploadedAt;}
}
