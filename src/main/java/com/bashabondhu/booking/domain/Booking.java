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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "ix_bookings_reference", columnList = "booking_reference", unique = true),
        @Index(name = "ix_bookings_status_schedule", columnList = "status, scheduled_at"),
        @Index(name = "ix_bookings_location_schedule", columnList = "location_id, scheduled_at"),
        @Index(name = "ix_bookings_service_schedule", columnList = "service_id, scheduled_at")
})
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_reference", nullable = false, unique = true, length = 32)
    private String bookingReference;
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;
    @Column(name = "provider_id")
    private UUID providerId;
    @Column(name = "service_id", nullable = false)
    private UUID serviceId;
    @Column(name = "location_id", nullable = false)
    private UUID locationId;
    @Column(name = "service_address", nullable = false, length = 500)
    private String serviceAddress;
    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;
    @Column(name = "booking_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal bookingValue;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private BookingStatus status;
    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;
    @Column(name = "dispute_summary", length = 1000)
    private String disputeSummary;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Booking() {}

    public Booking(String bookingReference, UUID customerId, UUID providerId, UUID serviceId, UUID locationId,
            String serviceAddress, Instant scheduledAt, BigDecimal bookingValue, BookingStatus status) {
        this.bookingReference = bookingReference;
        this.customerId = customerId;
        this.providerId = providerId;
        this.serviceId = serviceId;
        this.locationId = locationId;
        this.serviceAddress = serviceAddress;
        this.scheduledAt = scheduledAt;
        this.bookingValue = bookingValue;
        this.status = status;
    }

    public void overrideStatus(BookingStatus status, String reason) {
        changeStatus(status, reason);
    }
    public void assignProvider(UUID providerId) {
        if (status != BookingStatus.PENDING) throw new IllegalStateException("Only pending bookings can be assigned.");
        this.providerId = providerId;
    }
    public void changeStatus(BookingStatus status, String reason) {
        this.status = status;
        if (status == BookingStatus.CANCELLED) this.cancellationReason = reason;
        if (status == BookingStatus.DISPUTED) this.disputeSummary = reason;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getBookingReference() { return bookingReference; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; }
    public UUID getLocationId() { return locationId; }
    public String getServiceAddress() { return serviceAddress; }
    public Instant getScheduledAt() { return scheduledAt; }
    public BigDecimal getBookingValue() { return bookingValue; }
    public BookingStatus getStatus() { return status; }
    public String getCancellationReason() { return cancellationReason; }
    public String getDisputeSummary() { return disputeSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
