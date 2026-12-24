package com.bashabondhu.review.persistence;
import com.bashabondhu.review.domain.ReviewModerationHistory;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface ReviewModerationHistoryRepository extends JpaRepository<ReviewModerationHistory,UUID>{List<ReviewModerationHistory> findByReviewIdOrderByOccurredAtDesc(UUID reviewId);}
