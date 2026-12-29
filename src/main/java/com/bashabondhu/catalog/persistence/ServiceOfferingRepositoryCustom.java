package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServiceOffering;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ServiceOfferingRepositoryCustom {
    Page<ServiceOffering> search(String query, String categorySlug, Boolean active, Pageable pageable);
    List<ServiceOfferingRepository.PopularCatalogRow> findPopularActivePage(int limit, long offset, java.util.Set<String> activeCategorySlugs);
    long countActiveByCategorySlugs(java.util.Set<String> activeCategorySlugs);
    List<String> findActiveCategorySlugs();
    long countActiveCategories();
    List<ServiceOfferingRepository.CategoryPopularity> categoryPopularity();
}
