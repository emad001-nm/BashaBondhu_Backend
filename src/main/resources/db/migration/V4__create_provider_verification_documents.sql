CREATE TABLE provider_verification_documents (
    id BINARY(16) NOT NULL,
    provider_id BINARY(16) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    storage_key VARCHAR(512) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    uploaded_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_provider_verification_document_key UNIQUE (storage_key),
    INDEX ix_provider_verification_documents_provider (provider_id, uploaded_at),
    CONSTRAINT fk_provider_verification_documents_provider FOREIGN KEY (provider_id) REFERENCES users (id)
);
