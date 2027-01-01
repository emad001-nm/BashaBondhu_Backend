package com.bashabondhu.admin.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminActionReasonRequest(
        @NotBlank @Size(max = 500) String reason) {}
