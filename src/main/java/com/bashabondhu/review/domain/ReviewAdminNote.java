package com.bashabondhu.review.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "review_admin_notes")
@CompoundIndex(name = "ix_review_admin_note_time", def = "{'review_id': 1, 'created_at': -1}")
public class ReviewAdminNote {
    @Id private UUID id;
    @Field("review_id") private UUID reviewId;
    @Field("note_type") private String noteType;
    private String note;
    @Field("created_by") private UUID createdBy;
    @Field("created_at") private Instant createdAt;

    protected ReviewAdminNote() {}

    public ReviewAdminNote(UUID reviewId, String type, String note, UUID actor) {
        this.id = UUID.randomUUID();
        this.reviewId = reviewId;
        this.noteType = type;
        this.note = note;
        this.createdBy = actor;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getReviewId() { return reviewId; }
    public String getNoteType() { return noteType; }
    public String getNote() { return note; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
