package com.bashabondhu.provider.api;

import com.bashabondhu.auth.domain.AccountStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeProviderStatusRequest(@NotNull AccountStatus status,
                                          @NotBlank @Size(max = 500) String reason) {}
