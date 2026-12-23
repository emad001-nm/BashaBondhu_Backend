package com.bashabondhu.provider.persistence;

import com.bashabondhu.provider.domain.ProviderVerificationDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProviderVerificationDocumentRepository extends JpaRepository<ProviderVerificationDocument, UUID> {
    List<ProviderVerificationDocument> findByProviderIdOrderByUploadedAtDesc(UUID providerId);
}
