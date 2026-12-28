package com.bashabondhu.review.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "provider_review_responses")
@CompoundIndex(name = "ix_review_response_status_time", def = "{'status': 1, 'created_at': -1}")
public class ProviderReviewResponse {
    @Id private UUID id;
    @Field("review_id") @Indexed(name = "uk_provider_review_response", unique = true) private UUID reviewId;
    @Field("provider_id") private UUID providerId;
    private String body;
    private ProviderResponseStatus status;
    @Field("moderation_reason") private String moderationReason;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected ProviderReviewResponse() {}

    public ProviderReviewResponse(UUID reviewId, UUID providerId, String body) {
        if (reviewId == null || providerId == null || body == null || body.isBlank() || body.length() > 2000)
            throw new IllegalArgumentException("A provider response needs a review, provider and text of up to 2000 characters.");
        this.id = UUID.randomUUID();
        this.reviewId = reviewId;
        this.providerId = providerId;
        this.body = body.trim();
        this.status = ProviderResponseStatus.PENDING_REVIEW;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void moderate(ProviderResponseStatus next, String reason) {
        this.status = next;
        this.moderationReason = reason.trim();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getReviewId() { return reviewId; }
    public UUID getProviderId() { return providerId; }
    public String getBody() { return body; }
    public ProviderResponseStatus getStatus() { return status; }
    public String getModerationReason() { return moderationReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
