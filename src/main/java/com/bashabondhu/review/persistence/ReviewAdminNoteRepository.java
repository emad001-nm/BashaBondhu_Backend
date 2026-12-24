package com.bashabondhu.review.persistence;
import com.bashabondhu.review.domain.ReviewAdminNote;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface ReviewAdminNoteRepository extends JpaRepository<ReviewAdminNote,UUID>{List<ReviewAdminNote> findByReviewIdOrderByCreatedAtDesc(UUID reviewId);}
