package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "bookings")
@CompoundIndexes({
        @CompoundIndex(name = "ix_bookings_status_schedule", def = "{'status': 1, 'scheduled_at': 1}"),
        @CompoundIndex(name = "ix_bookings_location_schedule", def = "{'location_id': 1, 'scheduled_at': 1}"),
        @CompoundIndex(name = "ix_bookings_service_schedule", def = "{'service_id': 1, 'scheduled_at': 1}"),
        @CompoundIndex(name = "ix_bookings_status_service", def = "{'status': 1, 'service_id': 1}"),
        @CompoundIndex(name = "ix_bookings_provider_status_service", def = "{'provider_id': 1, 'status': 1, 'service_id': 1}"),
        @CompoundIndex(name = "ix_bookings_customer_schedule", def = "{'customer_id': 1, 'scheduled_at': -1}"),
        @CompoundIndex(name = "ix_bookings_provider_schedule", def = "{'provider_id': 1, 'scheduled_at': -1}")
})
public class Booking {
    @Id
    private UUID id;
    @Field("booking_reference")
    @Indexed(name = "ix_bookings_reference", unique = true)
    private String bookingReference;
    @Field("customer_id")
    private UUID customerId;
    @Field("provider_id")
    private UUID providerId;
    @Field("service_id")
    private UUID serviceId;
    @Field("location_id")
    private UUID locationId;
    @Field("service_address")
    private String serviceAddress;
    @Field("scheduled_at")
    private Instant scheduledAt;
    @Field("booking_value")
    private BigDecimal bookingValue;
    @Field("additional_fee")
    private BigDecimal additionalFee;
    @Field("booking_method")
    private BookingMethod bookingMethod;
    @Field("address_label")
    private AddressLabel addressLabel;
    @Field("problem_title")
    private String problemTitle;
    @Field("problem_description")
    private String problemDescription;
    @Field("special_instructions")
    private String specialInstructions;
    @Field("alternative_scheduled_at")
    private Instant alternativeScheduledAt;
    @Field("urgent_booking")
    private Boolean urgent;
    private BookingStatus status;
    @Field("cancellation_reason")
    private String cancellationReason;
    @Field("dispute_summary")
    private String disputeSummary;
    @Field("created_at")
    @Indexed(name = "ix_bookings_created")
    private Instant createdAt;
    @Field("updated_at")
    private Instant updatedAt;
    @Field("request_expires_at")
    private Instant requestExpiresAt;
    @Version
    private Long version;

    protected Booking() {}

    public Booking(String bookingReference, UUID customerId, UUID providerId, UUID serviceId, UUID locationId,
            String serviceAddress, Instant scheduledAt, BigDecimal bookingValue, BookingStatus status) {
        this.id = UUID.randomUUID();
        this.bookingReference = bookingReference;
        this.customerId = customerId;
        this.providerId = providerId;
        this.serviceId = serviceId;
        this.locationId = locationId;
        this.serviceAddress = serviceAddress;
        this.scheduledAt = scheduledAt;
        this.bookingValue = bookingValue;
        this.status = status;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
        if (status == BookingStatus.PENDING) {
            this.requestExpiresAt = this.createdAt.plus(Duration.ofHours(24));
        }
    }

    public void overrideStatus(BookingStatus status, String reason) {
        changeStatus(status, reason);
    }

    public void assignProvider(UUID providerId) {
        if (status != BookingStatus.PENDING) throw new IllegalStateException("Only pending bookings can be assigned.");
        this.providerId = providerId;
        this.updatedAt = Instant.now();
    }

    public void acceptQuotation(UUID providerId, BigDecimal agreedPrice) {
        if (status != BookingStatus.PENDING || this.providerId != null)
            throw new IllegalStateException("This booking is no longer open for a quotation.");
        this.providerId = providerId;
        this.bookingValue = agreedPrice;
        this.status = BookingStatus.PROVIDER_ASSIGNED;
        this.updatedAt = Instant.now();
    }

    public void changeStatus(BookingStatus status, String reason) {
        this.status = status;
        if (status == BookingStatus.CANCELLED) this.cancellationReason = reason;
        if (status == BookingStatus.DISPUTED) this.disputeSummary = reason;
        this.updatedAt = Instant.now();
    }

    public void applyRequestDetails(BookingMethod bookingMethod,
                                    AddressLabel addressLabel,
                                    String problemTitle,
                                    String problemDescription,
                                    String specialInstructions,
                                    Instant alternativeScheduledAt,
                                    boolean urgent,
                                    BigDecimal additionalFee) {
        this.bookingMethod = bookingMethod == null ? BookingMethod.INSTANT_BOOKING : bookingMethod;
        this.addressLabel = addressLabel;
        this.problemTitle = problemTitle == null || problemTitle.isBlank() ? null : problemTitle.trim();
        this.problemDescription = problemDescription == null || problemDescription.isBlank() ? null : problemDescription.trim();
        this.specialInstructions = specialInstructions == null || specialInstructions.isBlank() ? null : specialInstructions.trim();
        this.alternativeScheduledAt = alternativeScheduledAt;
        this.urgent = urgent;
        this.additionalFee = additionalFee;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getBookingReference() { return bookingReference; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; }
    public UUID getLocationId() { return locationId; }
    public String getServiceAddress() { return serviceAddress; }
    public Instant getScheduledAt() { return scheduledAt; }
    public BigDecimal getBookingValue() { return bookingValue; }
    public BigDecimal getAdditionalFee() { return additionalFee == null ? BigDecimal.ZERO : additionalFee; }
    public BookingMethod getBookingMethod() { return bookingMethod == null ? BookingMethod.INSTANT_BOOKING : bookingMethod; }
    public AddressLabel getAddressLabel() { return addressLabel; }
    public String getProblemTitle() { return problemTitle; }
    public String getProblemDescription() { return problemDescription; }
    public String getSpecialInstructions() { return specialInstructions; }
    public Instant getAlternativeScheduledAt() { return alternativeScheduledAt; }
    public boolean isUrgent() { return Boolean.TRUE.equals(urgent); }
    public BookingStatus getStatus() { return status; }
    public String getCancellationReason() { return cancellationReason; }
    public String getDisputeSummary() { return disputeSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getRequestExpiresAt() { return requestExpiresAt; }
}
