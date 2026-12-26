package com.bashabondhu.refund.persistence;
import com.bashabondhu.refund.domain.*;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface RefundRequestRepository extends JpaRepository<RefundRequest,UUID>,JpaSpecificationExecutor<RefundRequest>{long countByStatus(RefundStatus status);java.util.List<RefundRequest> findAllByPaymentIdOrderByCreatedAtAsc(UUID paymentId);}
