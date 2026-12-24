package com.bashabondhu.review.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="review_moderation_history",indexes=@Index(name="ix_review_moderation_history_time",columnList="review_id,occurred_at"))
public class ReviewModerationHistory{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="review_id",nullable=false)private UUID reviewId;
 @Column(name="target_type",nullable=false,length=24)private String targetType;
 @Column(name="target_id",nullable=false)private UUID targetId;
 @Column(name="previous_status",length=24)private String previousStatus;
 @Column(name="new_status",nullable=false,length=24)private String newStatus;
 @Column(name="policy_reference",length=100)private String policyReference;
 @Column(nullable=false,length=500)private String reason;
 @Column(name="changed_by",nullable=false)private UUID changedBy;
 @Column(name="occurred_at",nullable=false,updatable=false)private Instant occurredAt;
 protected ReviewModerationHistory(){}
 public ReviewModerationHistory(UUID reviewId,String targetType,UUID targetId,String previous,String next,String policy,String reason,UUID actor){this.reviewId=reviewId;this.targetType=targetType;this.targetId=targetId;previousStatus=previous;newStatus=next;policyReference=policy;this.reason=reason;changedBy=actor;occurredAt=Instant.now();}
 public UUID getId(){return id;}public UUID getReviewId(){return reviewId;}public String getTargetType(){return targetType;}public UUID getTargetId(){return targetId;}public String getPreviousStatus(){return previousStatus;}public String getNewStatus(){return newStatus;}public String getPolicyReference(){return policyReference;}public String getReason(){return reason;}public UUID getChangedBy(){return changedBy;}public Instant getOccurredAt(){return occurredAt;}
}
