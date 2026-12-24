package com.bashabondhu.review.persistence;
import com.bashabondhu.review.domain.*;import java.util.Optional;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface ProviderReviewResponseRepository extends JpaRepository<ProviderReviewResponse,UUID>{Optional<ProviderReviewResponse> findByReviewId(UUID reviewId);long countByStatus(ProviderResponseStatus status);}
