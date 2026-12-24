package com.bashabondhu.refund.persistence;
import com.bashabondhu.refund.domain.RefundReviewNote;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface RefundReviewNoteRepository extends JpaRepository<RefundReviewNote,UUID>{List<RefundReviewNote> findByRefundIdOrderByCreatedAtDesc(UUID refundId);}
