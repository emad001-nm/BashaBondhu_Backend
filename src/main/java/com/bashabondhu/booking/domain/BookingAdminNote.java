package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "booking_admin_notes")
@CompoundIndex(name = "ix_booking_notes_booking_time", def = "{'booking_id': 1, 'created_at': -1}")
public class BookingAdminNote {
    @Id
    private UUID id;
    @Field("booking_id")
    private UUID bookingId;
    @Field("author_id")
    private UUID authorId;
    private String note;
    @Field("created_at")
    private Instant createdAt;

    protected BookingAdminNote() {}
    public BookingAdminNote(UUID bookingId, UUID authorId, String note) {
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.authorId = authorId;
        this.note = note;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getAuthorId() { return authorId; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
