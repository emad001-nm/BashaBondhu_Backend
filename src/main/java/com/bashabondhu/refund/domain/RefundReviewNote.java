package com.bashabondhu.refund.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "refund_review_notes")
@CompoundIndex(name = "ix_refund_review_notes_time", def = "{'refund_id': 1, 'created_at': -1}")
public class RefundReviewNote {
    @Id private UUID id;
    @Field("refund_id") private UUID refundId;
    @Field("note_type") private String noteType;
    private String note;
    @Field("created_by") private UUID createdBy;
    @Field("created_at") private Instant createdAt;

    protected RefundReviewNote() {}

    public RefundReviewNote(UUID refundId, String type, String note, UUID actor) {
        this.id = UUID.randomUUID();
        this.refundId = refundId;
        this.noteType = type;
        this.note = note;
        this.createdBy = actor;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getRefundId() { return refundId; }
    public String getNoteType() { return noteType; }
    public String getNote() { return note; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
