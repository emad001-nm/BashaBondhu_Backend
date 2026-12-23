package com.bashabondhu.provider.api;

import java.time.Instant;
import java.util.UUID;

public record VerificationDocumentView(UUID id, UUID providerId, String documentType, String filename,
                                      String contentType, Instant uploadedAt) {}
