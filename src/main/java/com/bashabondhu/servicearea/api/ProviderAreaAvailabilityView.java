package com.bashabondhu.servicearea.api;

import com.bashabondhu.auth.domain.AccountStatus;
import java.util.UUID;

public record ProviderAreaAvailabilityView(UUID providerId, String fullName, String email, AccountStatus accountStatus,
        boolean assigned, boolean available) {}
