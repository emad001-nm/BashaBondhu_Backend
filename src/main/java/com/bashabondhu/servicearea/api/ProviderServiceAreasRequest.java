package com.bashabondhu.servicearea.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.List;
import java.util.UUID;

public record ProviderServiceAreasRequest(@NotNull @Size(max = 100) List<@Valid Selection> areas) {
    public record Selection(@NotNull UUID locationId, @Min(0) @Max(300) Integer travelDistanceKm) {}
}
