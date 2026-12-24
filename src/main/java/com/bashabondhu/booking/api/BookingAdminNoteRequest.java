package com.bashabondhu.booking.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingAdminNoteRequest(@NotBlank @Size(max = 2000) String note) {}
