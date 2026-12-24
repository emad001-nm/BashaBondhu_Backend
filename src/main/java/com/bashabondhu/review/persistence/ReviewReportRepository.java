package com.bashabondhu.review.persistence;
import com.bashabondhu.review.domain.*;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface ReviewReportRepository extends JpaRepository<ReviewReport,UUID>{long countByStatus(ReviewReportStatus status);long countByReviewId(UUID reviewId);long countByReviewIdAndStatusIn(UUID reviewId,java.util.Collection<ReviewReportStatus> statuses);java.util.List<ReviewReport> findByReviewIdOrderByCreatedAtDesc(UUID reviewId);}
