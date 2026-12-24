package com.bashabondhu.catalog.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ServiceStatusRequest(boolean active, @NotBlank @Size(max = 500) String reason) {}
