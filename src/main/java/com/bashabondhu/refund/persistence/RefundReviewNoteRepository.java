package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundReviewNote;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface RefundReviewNoteRepository extends MongoRepository<RefundReviewNote, UUID> {
    List<RefundReviewNote> findByRefundIdOrderByCreatedAtDesc(UUID refundId);
}
