package com.bashabondhu.booking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking_admin_notes", indexes = @Index(name = "ix_booking_notes_booking_time", columnList = "booking_id, created_at"))
public class BookingAdminNote {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Column(name = "author_id", nullable = false)
    private UUID authorId;
    @Column(nullable = false, length = 2000)
    private String note;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BookingAdminNote() {}
    public BookingAdminNote(UUID bookingId, UUID authorId, String note) {
        this.bookingId = bookingId; this.authorId = authorId; this.note = note;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getAuthorId() { return authorId; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
