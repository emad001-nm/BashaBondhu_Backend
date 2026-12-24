package com.bashabondhu.review.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="customer_reviews",indexes={@Index(name="ix_review_provider_created",columnList="provider_id,created_at"),@Index(name="ix_review_customer_created",columnList="customer_id,created_at"),@Index(name="ix_review_visibility_created",columnList="visibility,created_at")},uniqueConstraints=@UniqueConstraint(name="uk_review_booking_customer",columnNames={"booking_id","customer_id"}))
public class CustomerReview{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="booking_id",nullable=false)private UUID bookingId;
 @Column(name="customer_id",nullable=false)private UUID customerId;
 @Column(name="provider_id",nullable=false)private UUID providerId;
 @Column(name="service_id",nullable=false)private UUID serviceId;
 @Column(nullable=false)private int rating;
 @Column(nullable=false,length=3000)private String body;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=16)private ReviewVisibility visibility;
 @Column(name="moderation_reason",length=500)private String moderationReason;
 @Column(name="policy_reference",length=100)private String policyReference;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected CustomerReview(){}
 public CustomerReview(UUID bookingId,UUID customerId,UUID providerId,UUID serviceId,int rating,String body){if(bookingId==null||customerId==null||providerId==null||serviceId==null)throw new IllegalArgumentException("A review must reference its booking, customer, provider and service.");if(rating<1||rating>5)throw new IllegalArgumentException("Rating must be from 1 to 5.");if(body==null||body.isBlank()||body.length()>3000)throw new IllegalArgumentException("Review text is required and must be 3000 characters or fewer.");this.bookingId=bookingId;this.customerId=customerId;this.providerId=providerId;this.serviceId=serviceId;this.rating=rating;this.body=body.trim();visibility=ReviewVisibility.PUBLISHED;}
 public void moderate(ReviewVisibility next,String reason,String policy){visibility=next;moderationReason=reason.trim();policyReference=policy.trim();updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public UUID getBookingId(){return bookingId;}public UUID getCustomerId(){return customerId;}public UUID getProviderId(){return providerId;}public UUID getServiceId(){return serviceId;}public int getRating(){return rating;}public String getBody(){return body;}public ReviewVisibility getVisibility(){return visibility;}public String getModerationReason(){return moderationReason;}public String getPolicyReference(){return policyReference;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
