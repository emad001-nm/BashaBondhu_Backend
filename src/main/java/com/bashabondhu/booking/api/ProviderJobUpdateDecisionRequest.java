package com.bashabondhu.booking.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProviderJobUpdateDecisionRequest(@NotNull Boolean approved, @Size(max = 500) String reason) {}
