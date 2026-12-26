package com.bashabondhu.booking.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="provider_booking_declines", uniqueConstraints=@UniqueConstraint(name="uk_provider_booking_decline", columnNames={"provider_id","booking_id"}))
public class ProviderBookingDecline {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="provider_id",nullable=false) private UUID providerId;
    @Column(name="booking_id",nullable=false) private UUID bookingId;
    @Column(nullable=false,length=500) private String reason;
    @Column(name="created_at",nullable=false) private Instant createdAt;
    protected ProviderBookingDecline(){}
    public ProviderBookingDecline(UUID providerId,UUID bookingId,String reason){this.providerId=providerId;this.bookingId=bookingId;this.reason=reason;}
    @PrePersist void created(){createdAt=Instant.now();}
}
