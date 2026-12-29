package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface CustomerReviewRepositoryCustom {
    List<CustomerReviewRepository.ServiceReviewSummary> summarizeByService(ReviewVisibility visibility);
    List<CustomerReviewRepository.ProviderReviewSummary> summarizeByProviders(
            Collection<UUID> providerIds, ReviewVisibility visibility);
    long countBurstFlagged(Instant since, int minimum);
    Set<UUID> burstCustomerIds(Instant since, int minimum);
    Page<CustomerReview> search(String query, Set<UUID> userIds, ReviewVisibility visibility,
                                Integer rating, boolean reportedOnly, boolean suspiciousOnly, Pageable pageable);
}
