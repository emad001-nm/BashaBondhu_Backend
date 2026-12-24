package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.BookingStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingTransitionRequest(@NotNull BookingStatus status, @Size(max = 500) String reason) {}
