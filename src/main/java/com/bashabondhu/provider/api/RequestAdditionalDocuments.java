package com.bashabondhu.provider.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestAdditionalDocuments(@NotBlank @Size(max = 500) String reason) {}
