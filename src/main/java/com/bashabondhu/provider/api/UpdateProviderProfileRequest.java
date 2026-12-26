package com.bashabondhu.provider.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.LocalDate;
import java.util.List;

public record UpdateProviderProfileRequest(
        @Size(max = 120) String displayName,
        @Size(max = 1000) String photoUrl,
        @Size(max = 2000) String introduction,
        @Min(0) @Max(60) Integer yearsOfExperience,
        @Size(max = 2000) String educationTraining,
        @Size(max = 12) List<@Size(max = 50) String> languages,
        boolean bookingAvailable,
        @Size(max = 25) List<@Size(max = 80) String> skills,
        @Size(max = 7) List<@Valid ScheduleSlotRequest> workingSchedule,
        @Size(max = 100) List<@Valid BlockedDateRequest> blockedDates,
        @Size(max = 12) List<@Valid PortfolioItemRequest> portfolioImages
) {
    public record ScheduleSlotRequest(
            @NotNull DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            LocalTime breakStart,
            LocalTime breakEnd,
            boolean active
    ) {}

    public record BlockedDateRequest(@NotNull LocalDate date, boolean holiday, @Size(max = 100) String label) {}

    public record PortfolioItemRequest(
            java.util.UUID itemId,
            @NotNull @Size(max = 1000) String imageUrl,
            @NotBlank @Size(max = 120) String title,
            @Size(max = 1000) String description,
            @Size(max = 120) String serviceCategory,
            LocalDate completedAt,
            @Size(max = 180) String caption
    ) {}
}
