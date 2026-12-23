package com.bashabondhu.provider.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "provider_verification_documents", indexes = {
        @Index(name = "ix_provider_verification_documents_provider", columnList = "provider_id, uploaded_at")
}, uniqueConstraints = @UniqueConstraint(name = "uk_provider_verification_document_key", columnNames = "storage_key"))
public class ProviderVerificationDocument {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "provider_id", nullable = false)
    private UUID providerId;
    @Column(name = "document_type", nullable = false, length = 60)
    private String documentType;
    @Column(name = "storage_key", nullable = false, length = 512)
    private String storageKey;
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;
    @Column(name = "content_type", nullable = false, length = 120)
    private String contentType;
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    protected ProviderVerificationDocument() {}
    public ProviderVerificationDocument(UUID providerId, String documentType, String storageKey,
                                        String originalFilename, String contentType) {
        this.providerId = providerId;
        this.documentType = documentType;
        this.storageKey = storageKey;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
    }
    @PrePersist void onCreate() { uploadedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getProviderId() { return providerId; }
    public String getDocumentType() { return documentType; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public Instant getUploadedAt() { return uploadedAt; }
}
