package com.bashabondhu.review.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "customer_reviews")
@CompoundIndexes({
        @CompoundIndex(name = "uk_review_booking_customer", def = "{'booking_id': 1, 'customer_id': 1}", unique = true),
        @CompoundIndex(name = "ix_review_provider_created", def = "{'provider_id': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_review_customer_created", def = "{'customer_id': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_review_visibility_created", def = "{'visibility': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_review_visibility_service", def = "{'visibility': 1, 'service_id': 1}"),
        @CompoundIndex(name = "ix_review_service_visibility_created", def = "{'service_id': 1, 'visibility': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_review_provider_visibility_rating", def = "{'provider_id': 1, 'visibility': 1, 'rating': 1}")
})
public class CustomerReview {
    @Id private UUID id;
    @Field("booking_id") private UUID bookingId;
    @Field("customer_id") private UUID customerId;
    @Field("provider_id") private UUID providerId;
    @Field("service_id") private UUID serviceId;
    private int rating;
    private String body;
    private ReviewVisibility visibility;
    @Field("moderation_reason") private String moderationReason;
    @Field("policy_reference") private String policyReference;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected CustomerReview() {}

    public CustomerReview(UUID bookingId, UUID customerId, UUID providerId, UUID serviceId, int rating, String body) {
        if (bookingId == null || customerId == null || providerId == null || serviceId == null)
            throw new IllegalArgumentException("A review must reference its booking, customer, provider and service.");
        if (rating < 1 || rating > 5)
            throw new IllegalArgumentException("Rating must be from 1 to 5.");
        if (body == null || body.isBlank() || body.length() > 3000)
            throw new IllegalArgumentException("Review text is required and must be 3000 characters or fewer.");
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.providerId = providerId;
        this.serviceId = serviceId;
        this.rating = rating;
        this.body = body.trim();
        this.visibility = ReviewVisibility.PUBLISHED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void moderate(ReviewVisibility next, String reason, String policy) {
        this.visibility = next;
        this.moderationReason = reason.trim();
        this.policyReference = policy.trim();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; }
    public int getRating() { return rating; }
    public String getBody() { return body; }
    public ReviewVisibility getVisibility() { return visibility; }
    public String getModerationReason() { return moderationReason; }
    public String getPolicyReference() { return policyReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
