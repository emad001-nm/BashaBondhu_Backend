package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.AddressLabel;
import com.bashabondhu.booking.domain.BookingMethod;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record CreateBookingRequest(
        @NotNull UUID serviceId,
        @NotNull UUID locationId,
        @NotBlank @Size(max = 500) String serviceAddress,
        @NotNull @Future Instant scheduledAt,
        Instant alternativeScheduledAt,
        BookingMethod bookingMethod,
        AddressLabel addressLabel,
        @Size(max = 160) String problemTitle,
        @Size(max = 2000) String problemDescription,
        @Size(max = 1000) String specialInstructions,
        Boolean urgent
) {}
