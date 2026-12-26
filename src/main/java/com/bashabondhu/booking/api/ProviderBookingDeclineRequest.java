package com.bashabondhu.booking.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProviderBookingDeclineRequest(@NotBlank @Size(max=500) String reason) {}
