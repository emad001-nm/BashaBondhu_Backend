package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.ReviewAdminNote;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface ReviewAdminNoteRepository extends MongoRepository<ReviewAdminNote, UUID> {
    List<ReviewAdminNote> findByReviewIdOrderByCreatedAtDesc(UUID reviewId);
}
