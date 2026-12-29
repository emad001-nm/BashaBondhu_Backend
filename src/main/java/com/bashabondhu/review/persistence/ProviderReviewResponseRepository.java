package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.ProviderReviewResponse;
import com.bashabondhu.review.domain.ProviderResponseStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderReviewResponseRepository extends MongoRepository<ProviderReviewResponse, UUID> {
    Optional<ProviderReviewResponse> findByReviewId(UUID reviewId);
    List<ProviderReviewResponse> findByReviewIdIn(Collection<UUID> reviewIds);
    List<ProviderReviewResponse> findAllByReviewIdInAndStatus(Collection<UUID> reviewIds, ProviderResponseStatus status);
    long countByStatus(ProviderResponseStatus status);
}
