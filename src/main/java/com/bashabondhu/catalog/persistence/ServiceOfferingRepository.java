package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServiceOffering;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.UUID;

public interface ServiceOfferingRepository extends MongoRepository<ServiceOffering, UUID>, ServiceOfferingRepositoryCustom {
    interface CategoryPopularity { String getLabel(); Long getValue(); }
    interface PopularCatalogRow {
        UUID getId();
        Long getBookingCount();
        Double getAverageRating();
        Long getReviewCount();
    }

    Page<ServiceOffering> findByActiveTrue(Pageable pageable);
    Page<ServiceOffering> findByActiveTrueAndCategorySlugIgnoreCase(String categorySlug, Pageable pageable);
    Optional<ServiceOffering> findByIdAndActiveTrue(UUID id);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
    long countByActiveTrue();
}
