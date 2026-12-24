package com.bashabondhu.review.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="provider_review_responses",indexes=@Index(name="ix_review_response_status_time",columnList="status,created_at"),uniqueConstraints=@UniqueConstraint(name="uk_provider_review_response",columnNames="review_id"))
public class ProviderReviewResponse{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="review_id",nullable=false,unique=true)private UUID reviewId;
 @Column(name="provider_id",nullable=false)private UUID providerId;
 @Column(nullable=false,length=2000)private String body;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=20)private ProviderResponseStatus status;
 @Column(name="moderation_reason",length=500)private String moderationReason;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected ProviderReviewResponse(){}
 public ProviderReviewResponse(UUID reviewId,UUID providerId,String body){if(reviewId==null||providerId==null||body==null||body.isBlank()||body.length()>2000)throw new IllegalArgumentException("A provider response needs a review, provider and text of up to 2000 characters.");this.reviewId=reviewId;this.providerId=providerId;this.body=body.trim();status=ProviderResponseStatus.PENDING_REVIEW;}
 public void moderate(ProviderResponseStatus next,String reason){status=next;moderationReason=reason.trim();updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public UUID getReviewId(){return reviewId;}public UUID getProviderId(){return providerId;}public String getBody(){return body;}public ProviderResponseStatus getStatus(){return status;}public String getModerationReason(){return moderationReason;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
