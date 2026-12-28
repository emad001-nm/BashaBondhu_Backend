package com.bashabondhu.review.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "review_reports")
@CompoundIndexes({
        @CompoundIndex(name = "ix_review_report_status_created", def = "{'status': 1, 'created_at': -1}"),
        @CompoundIndex(name = "ix_review_report_review", def = "{'review_id': 1, 'created_at': -1}")
})
public class ReviewReport {
    @Id private UUID id;
    @Field("review_id") private UUID reviewId;
    @Field("reported_by") private UUID reportedBy;
    private String category;
    private String reason;
    private ReviewReportStatus status;
    @Field("resolution_note") private String resolutionNote;
    @Field("reviewed_by") private UUID reviewedBy;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;

    protected ReviewReport() {}

    public ReviewReport(UUID reviewId, UUID reporter, String category, String reason) {
        this.id = UUID.randomUUID();
        this.reviewId = reviewId;
        this.reportedBy = reporter;
        this.category = category.trim();
        this.reason = reason.trim();
        this.status = ReviewReportStatus.OPEN;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void moderate(ReviewReportStatus status, String note, UUID actor) {
        this.status = status;
        this.resolutionNote = note.trim();
        this.reviewedBy = actor;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getReviewId() { return reviewId; }
    public UUID getReportedBy() { return reportedBy; }
    public String getCategory() { return category; }
    public String getReason() { return reason; }
    public ReviewReportStatus getStatus() { return status; }
    public String getResolutionNote() { return resolutionNote; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
