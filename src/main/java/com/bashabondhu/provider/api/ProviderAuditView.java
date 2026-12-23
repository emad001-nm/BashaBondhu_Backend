package com.bashabondhu.provider.api;

import java.time.Instant;
import java.util.UUID;

public record ProviderAuditView(UUID id, UUID actorId, String actionType, String entityType, String entityId,
                                String previousValue, String newValue, String remoteAddress, Instant occurredAt) {}
