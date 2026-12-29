package com.bashabondhu.review.persistence;

import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CustomerReviewRepository extends MongoRepository<CustomerReview, UUID>, CustomerReviewRepositoryCustom {
    interface ServiceReviewSummary { UUID getServiceId(); Double getAverageRating(); Long getReviewCount(); }
    interface ProviderReviewSummary { UUID getProviderId(); Double getAverageRating(); Long getReviewCount(); }

    List<CustomerReview> findByServiceIdAndVisibilityOrderByCreatedAtDesc(UUID serviceId, ReviewVisibility visibility);
    long countByVisibility(ReviewVisibility visibility);
    @Query(value = "{ 'customer_id': ?0, 'created_at': { '$gte': ?1, '$lt': ?2 } }", count = true)
    long countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID customerId, Instant from, Instant to);
    List<CustomerReview> findByProviderIdAndVisibility(UUID providerId, ReviewVisibility visibility);
    List<CustomerReview> findByProviderIdInAndVisibility(Collection<UUID> providerIds, ReviewVisibility visibility);
    List<CustomerReview> findTop12ByVisibilityAndRatingGreaterThanEqualOrderByCreatedAtDesc(ReviewVisibility visibility, int minRating);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<CustomerReview> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
