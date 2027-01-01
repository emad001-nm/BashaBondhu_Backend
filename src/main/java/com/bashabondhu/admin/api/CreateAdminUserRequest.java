package com.bashabondhu.admin.api;

import com.bashabondhu.auth.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAdminUserRequest(
        @NotBlank @Size(min = 2, max = 160) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @Pattern(regexp = "^$|^\\+?[0-9]{8,15}$", message = "Phone must contain 8 to 15 digits, with optional + prefix") String phone,
        Role role) {}
