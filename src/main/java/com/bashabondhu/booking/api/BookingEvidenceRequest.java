package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.BookingEvidenceStage;
import jakarta.validation.constraints.*;

public record BookingEvidenceRequest(@NotNull BookingEvidenceStage stage,@NotBlank @Size(max=240) String filename,
        @NotBlank @Pattern(regexp="image/jpeg|image/png|application/pdf") String contentType,
        @Positive @Max(10485760) long sizeBytes) {}
