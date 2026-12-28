package com.bashabondhu.provider.persistence;

import com.bashabondhu.provider.domain.ProviderVerificationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface ProviderVerificationDocumentRepository extends MongoRepository<ProviderVerificationDocument, UUID> {
    List<ProviderVerificationDocument> findByProviderIdOrderByUploadedAtDesc(UUID providerId);
}
