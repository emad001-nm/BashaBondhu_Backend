package com.bashabondhu.review.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "review_moderation_history")
@CompoundIndex(name = "ix_review_moderation_history_time", def = "{'review_id': 1, 'occurred_at': -1}")
public class ReviewModerationHistory {
    @Id private UUID id;
    @Field("review_id") private UUID reviewId;
    @Field("target_type") private String targetType;
    @Field("target_id") private UUID targetId;
    @Field("previous_status") private String previousStatus;
    @Field("new_status") private String newStatus;
    @Field("policy_reference") private String policyReference;
    private String reason;
    @Field("changed_by") private UUID changedBy;
    @Field("occurred_at") private Instant occurredAt;

    protected ReviewModerationHistory() {}

    public ReviewModerationHistory(UUID reviewId, String targetType, UUID targetId, String previous,
                                   String next, String policy, String reason, UUID actor) {
        this.id = UUID.randomUUID();
        this.reviewId = reviewId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.previousStatus = previous;
        this.newStatus = next;
        this.policyReference = policy;
        this.reason = reason;
        this.changedBy = actor;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getReviewId() { return reviewId; }
    public String getTargetType() { return targetType; }
    public UUID getTargetId() { return targetId; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getPolicyReference() { return policyReference; }
    public String getReason() { return reason; }
    public UUID getChangedBy() { return changedBy; }
    public Instant getOccurredAt() { return occurredAt; }
}
