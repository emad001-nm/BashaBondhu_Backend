package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServiceOffering;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, UUID>, JpaSpecificationExecutor<ServiceOffering> {
    interface CategoryPopularity { String getLabel(); Long getValue(); }
    interface PopularCatalogRow {
        byte[] getId();
        Long getBookingCount();
        Double getAverageRating();
        Long getReviewCount();
    }
    interface ServiceTaskRow {
        UUID getServiceId();
        String getTask();
    }

    Page<ServiceOffering> findByActiveTrue(Pageable pageable);
    Page<ServiceOffering> findByActiveTrueAndCategorySlugIgnoreCase(String categorySlug, Pageable pageable);
    Optional<ServiceOffering> findByIdAndActiveTrue(UUID id);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
    long countByActiveTrue();

    @Query("select s.id as serviceId, task as task from ServiceOffering s join s.includedTasks task " +
            "where s.id in :ids order by s.id, index(task)")
    List<ServiceTaskRow> findIncludedTasksForServices(@Param("ids") List<UUID> ids);

    @Query("select s.id as serviceId, task as task from ServiceOffering s join s.excludedTasks task " +
            "where s.id in :ids order by s.id, index(task)")
    List<ServiceTaskRow> findExcludedTasksForServices(@Param("ids") List<UUID> ids);

    @Query("select s.id as serviceId, requirement as task from ServiceOffering s join s.requirements requirement " +
            "where s.id in :ids order by s.id, index(requirement)")
    List<ServiceTaskRow> findRequirementsForServices(@Param("ids") List<UUID> ids);

    @Query(value = "SELECT s.id AS id, COALESCE(b.booking_count, 0) AS bookingCount, " +
            "r.average_rating AS averageRating, COALESCE(r.review_count, 0) AS reviewCount " +
            "FROM services s " +
            "LEFT JOIN (SELECT service_id, COUNT(*) AS booking_count FROM bookings " +
            "WHERE status NOT IN ('CANCELLED','REJECTED','EXPIRED') GROUP BY service_id) b ON b.service_id = s.id " +
            "LEFT JOIN (SELECT service_id, AVG(rating) AS average_rating, COUNT(*) AS review_count " +
            "FROM customer_reviews WHERE visibility = 'PUBLISHED' GROUP BY service_id) r ON r.service_id = s.id " +
            "WHERE s.active = TRUE " +
            "ORDER BY COALESCE(b.booking_count, 0) DESC, COALESCE(r.average_rating, 0) DESC, s.name ASC " +
            "LIMIT :limit OFFSET :offset", nativeQuery = true)
    List<PopularCatalogRow> findPopularActivePage(@Param("limit") int limit, @Param("offset") long offset);

    @Query("select distinct service.categorySlug from ServiceOffering service where service.active = true order by service.categorySlug")
    List<String> findActiveCategorySlugs();

    @Query("select count(distinct service.categorySlug) from ServiceOffering service where service.active = true")
    long countActiveCategories();

    @Query(value = "SELECT category_slug AS label, COUNT(*) AS value FROM services " +
            "WHERE active = TRUE GROUP BY category_slug ORDER BY value DESC LIMIT 8", nativeQuery = true)
    List<CategoryPopularity> categoryPopularity();
}
