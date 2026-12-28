package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.ReviewModerationHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface ReviewModerationHistoryRepository extends MongoRepository<ReviewModerationHistory, UUID> {
    List<ReviewModerationHistory> findByReviewIdOrderByOccurredAtDesc(UUID reviewId);
}
