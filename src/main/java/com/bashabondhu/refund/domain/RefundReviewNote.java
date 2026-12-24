package com.bashabondhu.refund.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="refund_review_notes",indexes=@Index(name="ix_refund_review_notes_time",columnList="refund_id,created_at"))
public class RefundReviewNote{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="refund_id",nullable=false)private UUID refundId;
 @Column(name="note_type",nullable=false,length=24)private String noteType;
 @Column(nullable=false,length=1500)private String note;
 @Column(name="created_by",nullable=false)private UUID createdBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 protected RefundReviewNote(){}
 public RefundReviewNote(UUID refundId,String type,String note,UUID actor){this.refundId=refundId;noteType=type;this.note=note;createdBy=actor;createdAt=Instant.now();}
 public UUID getId(){return id;}public UUID getRefundId(){return refundId;}public String getNoteType(){return noteType;}public String getNote(){return note;}public UUID getCreatedBy(){return createdBy;}public Instant getCreatedAt(){return createdAt;}
}
