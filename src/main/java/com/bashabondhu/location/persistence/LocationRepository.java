package com.bashabondhu.location.persistence;

import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LocationRepository extends MongoRepository<LocationNode, UUID> {
    List<LocationNode> findAllByOrderByLevelAscNameAsc();
    List<LocationNode> findByParentIdOrderByNameAsc(UUID parentId);
    List<LocationNode> findByParentIdIsNullOrderByNameAsc();
    List<LocationNode> findByLevelAndActiveTrueOrderByNameAsc(LocationLevel level);
    boolean existsByParentIdAndCodeIgnoreCase(UUID parentId, String code);
    boolean existsByParentIdIsNullAndCodeIgnoreCase(String code);
    boolean existsByParentId(UUID parentId);
    Optional<LocationNode> findByParentIdIsNullAndCodeIgnoreCase(String code);
    Optional<LocationNode> findByParentIdAndCodeIgnoreCase(UUID parentId, String code);
    long countByLevelAndActiveTrue(LocationLevel level);
}
