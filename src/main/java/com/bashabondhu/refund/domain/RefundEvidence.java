package com.bashabondhu.refund.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="refund_evidence",indexes=@Index(name="ix_refund_evidence_request",columnList="refund_id,uploaded_at"),uniqueConstraints=@UniqueConstraint(name="uk_refund_evidence_key",columnNames="storage_key"))
public class RefundEvidence{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="refund_id",nullable=false)private UUID refundId;
 @Column(name="storage_key",nullable=false,length=500)private String storageKey;
 @Column(name="original_filename",nullable=false,length=180)private String originalFilename;
 @Column(name="content_type",nullable=false,length=100)private String contentType;
 @Column(name="uploaded_by",nullable=false)private UUID uploadedBy;
 @Column(name="uploaded_at",nullable=false,updatable=false)private Instant uploadedAt;
 protected RefundEvidence(){}
 public RefundEvidence(UUID refundId,String storageKey,String filename,String type,UUID uploadedBy){this.refundId=refundId;this.storageKey=storageKey;originalFilename=filename;contentType=type;this.uploadedBy=uploadedBy;uploadedAt=Instant.now();}
 public UUID getId(){return id;}public UUID getRefundId(){return refundId;}public String getStorageKey(){return storageKey;}public String getOriginalFilename(){return originalFilename;}public String getContentType(){return contentType;}public UUID getUploadedBy(){return uploadedBy;}public Instant getUploadedAt(){return uploadedAt;}
}
