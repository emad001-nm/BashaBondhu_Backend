package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.ReviewReport;
import com.bashabondhu.review.domain.ReviewReportStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ReviewReportRepository extends MongoRepository<ReviewReport, UUID> {
    long countByStatus(ReviewReportStatus status);
    long countByReviewId(UUID reviewId);
    long countByReviewIdAndStatusIn(UUID reviewId, Collection<ReviewReportStatus> statuses);
    List<ReviewReport> findByReviewIdOrderByCreatedAtDesc(UUID reviewId);
    List<ReviewReport> findByReviewIdIn(Collection<UUID> reviewIds);
}
