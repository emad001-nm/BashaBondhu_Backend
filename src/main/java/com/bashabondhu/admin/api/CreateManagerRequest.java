package com.bashabondhu.admin.api;

import com.bashabondhu.admin.domain.ManagerPermission;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CreateManagerRequest(
        @NotBlank @Size(max = 160) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @Pattern(regexp = "^$|^\\+?[0-9]{8,15}$", message = "Phone must contain 8 to 15 digits, with optional + prefix") String phone,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotNull Set<String> categorySlugs,
        @NotNull Set<String> regions,
        @NotNull Set<ManagerPermission> permissions) {}
