package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServiceCategory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceCategoryRepository extends MongoRepository<ServiceCategory, UUID> {
    Optional<ServiceCategory> findBySlugIgnoreCase(String slug);
    List<ServiceCategory> findAllByOrderByParentIdAscDisplayOrderAscNameAsc();
    List<ServiceCategory> findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc();
    List<ServiceCategory> findByParentIdAndActiveTrueOrderByDisplayOrderAscNameAsc(UUID parentId);
    List<ServiceCategory> findByParentIdOrderByDisplayOrderAscNameAsc(UUID parentId);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCaseAndActiveTrue(String slug);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
    boolean existsByParentId(UUID parentId);
    boolean existsByParentIdAndActiveTrue(UUID parentId);
    long countByActiveTrue();
}
