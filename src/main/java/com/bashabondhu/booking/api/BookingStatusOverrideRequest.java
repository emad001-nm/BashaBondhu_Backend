package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.BookingStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingStatusOverrideRequest(@NotNull BookingStatus status,
        @NotBlank @Size(max = 500) String reason) {}
