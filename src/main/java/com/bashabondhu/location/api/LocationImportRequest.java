package com.bashabondhu.location.api;

import com.bashabondhu.location.domain.LocationLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record LocationImportRequest(@NotEmpty @Size(max = 10000) List<@Valid Row> locations) {
    public record Row(@Size(max = 40) String parentCode, @NotNull LocationLevel level, @NotBlank @Size(max = 120) String name,
                      @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Za-z0-9_-]+") String code, UUID regionalOperatorId) {}
}
