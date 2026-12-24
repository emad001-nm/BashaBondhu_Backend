package com.bashabondhu.review.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="review_admin_notes",indexes=@Index(name="ix_review_admin_note_time",columnList="review_id,created_at"))
public class ReviewAdminNote{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="review_id",nullable=false)private UUID reviewId;
 @Column(nullable=false,length=24)private String noteType;
 @Column(nullable=false,length=1500)private String note;
 @Column(name="created_by",nullable=false)private UUID createdBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 protected ReviewAdminNote(){}
 public ReviewAdminNote(UUID reviewId,String type,String note,UUID actor){this.reviewId=reviewId;noteType=type;this.note=note;createdBy=actor;createdAt=Instant.now();}
 public UUID getId(){return id;}public UUID getReviewId(){return reviewId;}public String getNoteType(){return noteType;}public String getNote(){return note;}public UUID getCreatedBy(){return createdBy;}public Instant getCreatedAt(){return createdAt;}
}
