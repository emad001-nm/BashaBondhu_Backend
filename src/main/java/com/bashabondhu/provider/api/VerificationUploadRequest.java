package com.bashabondhu.provider.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record VerificationUploadRequest(@NotBlank @Size(max = 60) String documentType,
                                        @NotBlank @Size(max = 255) String filename,
                                        @NotBlank @Size(max = 120) String contentType,
                                        @NotNull @Positive Long sizeBytes) {}
