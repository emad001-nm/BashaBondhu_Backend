package com.bashabondhu.booking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking_status_history", indexes = @Index(name = "ix_booking_history_booking_time", columnList = "booking_id, occurred_at"))
public class BookingStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 24)
    private BookingStatus previousStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 24)
    private BookingStatus newStatus;
    @Column(nullable = false, length = 500)
    private String reason;
    @Column(name = "changed_by", nullable = false)
    private UUID changedBy;
    @Column(name = "source", nullable = false, length = 32)
    private String source;
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected BookingStatusHistory() {}
    public BookingStatusHistory(UUID bookingId, BookingStatus previousStatus, BookingStatus newStatus,
            String reason, UUID changedBy, String source) {
        this.bookingId = bookingId; this.previousStatus = previousStatus; this.newStatus = newStatus;
        this.reason = reason; this.changedBy = changedBy; this.source = source;
    }
    @PrePersist void onCreate() { occurredAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public BookingStatus getPreviousStatus() { return previousStatus; }
    public BookingStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getChangedBy() { return changedBy; }
    public String getSource() { return source; }
    public Instant getOccurredAt() { return occurredAt; }
}
