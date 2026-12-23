package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServiceOffering;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, UUID> {
    interface CategoryPopularity { String getLabel(); Long getValue(); }

    Page<ServiceOffering> findByActiveTrue(Pageable pageable);
    Page<ServiceOffering> findByActiveTrueAndCategorySlugIgnoreCase(String categorySlug, Pageable pageable);
    Optional<ServiceOffering> findByIdAndActiveTrue(UUID id);
    long countByActiveTrue();

    @Query("select count(distinct service.categorySlug) from ServiceOffering service where service.active = true")
    long countActiveCategories();

    @Query(value = "SELECT category_slug AS label, COUNT(*) AS value FROM services " +
            "WHERE active = TRUE GROUP BY category_slug ORDER BY value DESC LIMIT 8", nativeQuery = true)
    List<CategoryPopularity> categoryPopularity();
}
