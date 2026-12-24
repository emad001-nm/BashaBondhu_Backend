package com.bashabondhu.admin.api;

import java.time.Instant;
import java.util.UUID;

public record AdminAuditView(UUID id, UUID actorId, String actorRole, String actionType, String entityType,
                             String entityId, String previousValue, String newValue,
                             String remoteAddress, String userAgent, Instant occurredAt) {}
