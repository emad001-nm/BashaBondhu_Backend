package com.bashabondhu.admin.api;

public record AdminUserCredentialResult(
        AdminUserView user,
        boolean emailSent,
        String message,
        String temporaryPassword) {}
