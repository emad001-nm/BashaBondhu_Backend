package com.bashabondhu.review.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="review_reports",indexes={@Index(name="ix_review_report_status_created",columnList="status,created_at"),@Index(name="ix_review_report_review",columnList="review_id,created_at")})
public class ReviewReport{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="review_id",nullable=false)private UUID reviewId;
 @Column(name="reported_by",nullable=false)private UUID reportedBy;
 @Column(nullable=false,length=80)private String category;
 @Column(nullable=false,length=1000)private String reason;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=20)private ReviewReportStatus status;
 @Column(name="resolution_note",length=500)private String resolutionNote;
 @Column(name="reviewed_by")private UUID reviewedBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 protected ReviewReport(){}
 public ReviewReport(UUID reviewId,UUID reporter,String category,String reason){this.reviewId=reviewId;reportedBy=reporter;this.category=category.trim();this.reason=reason.trim();status=ReviewReportStatus.OPEN;}
 public void moderate(ReviewReportStatus status,String note,UUID actor){this.status=status;resolutionNote=note.trim();reviewedBy=actor;updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public UUID getReviewId(){return reviewId;}public UUID getReportedBy(){return reportedBy;}public String getCategory(){return category;}public String getReason(){return reason;}public ReviewReportStatus getStatus(){return status;}public String getResolutionNote(){return resolutionNote;}public UUID getReviewedBy(){return reviewedBy;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
