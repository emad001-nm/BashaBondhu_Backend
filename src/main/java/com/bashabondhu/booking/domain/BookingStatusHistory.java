package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "booking_status_history")
@CompoundIndex(name = "ix_booking_history_booking_time", def = "{'booking_id': 1, 'occurred_at': -1}")
public class BookingStatusHistory {
    @Id
    private UUID id;
    @Field("booking_id")
    private UUID bookingId;
    @Field("previous_status")
    private BookingStatus previousStatus;
    @Field("new_status")
    private BookingStatus newStatus;
    private String reason;
    @Field("changed_by")
    private UUID changedBy;
    private String source;
    @Field("occurred_at")
    private Instant occurredAt;

    protected BookingStatusHistory() {}
    public BookingStatusHistory(UUID bookingId, BookingStatus previousStatus, BookingStatus newStatus,
            String reason, UUID changedBy, String source) {
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.changedBy = changedBy;
        this.source = source;
        this.occurredAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public BookingStatus getPreviousStatus() { return previousStatus; }
    public BookingStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getChangedBy() { return changedBy; }
    public String getSource() { return source; }
    public Instant getOccurredAt() { return occurredAt; }
}
