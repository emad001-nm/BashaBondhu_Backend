package com.bashabondhu.booking.api;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record CreateBookingRequest(@NotNull UUID serviceId, @NotNull UUID locationId,
        @NotBlank @Size(max = 500) String serviceAddress, @NotNull @Future Instant scheduledAt) {}
