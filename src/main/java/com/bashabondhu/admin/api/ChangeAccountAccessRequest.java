package com.bashabondhu.admin.api;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeAccountAccessRequest(
        @NotNull Role role,
        @NotNull AccountStatus status,
        @NotBlank @Size(max = 500) String reason) {}
