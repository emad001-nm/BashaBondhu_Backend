package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.ProviderReviewResponse;
import com.bashabondhu.review.domain.ProviderResponseStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.UUID;

public interface ProviderReviewResponseRepository extends MongoRepository<ProviderReviewResponse, UUID> {
    Optional<ProviderReviewResponse> findByReviewId(UUID reviewId);
    long countByStatus(ProviderResponseStatus status);
}
