package com.bashabondhu.provider.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "provider_verification_documents")
@CompoundIndex(name = "ix_provider_verification_documents_provider", def = "{'provider_id': 1, 'uploaded_at': -1}")
public class ProviderVerificationDocument {
    @Id
    private UUID id;
    @Field("provider_id")
    private UUID providerId;
    @Field("document_type")
    private String documentType;
    @Field("storage_key")
    @Indexed(name = "uk_provider_verification_document_key", unique = true)
    private String storageKey;
    @Field("original_filename")
    private String originalFilename;
    @Field("content_type")
    private String contentType;
    @Field("uploaded_at")
    private Instant uploadedAt;

    protected ProviderVerificationDocument() {}

    public ProviderVerificationDocument(UUID providerId, String documentType, String storageKey,
                                        String originalFilename, String contentType) {
        this.id = UUID.randomUUID();
        this.providerId = providerId;
        this.documentType = documentType;
        this.storageKey = storageKey;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.uploadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getProviderId() { return providerId; }
    public String getDocumentType() { return documentType; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public Instant getUploadedAt() { return uploadedAt; }
}
