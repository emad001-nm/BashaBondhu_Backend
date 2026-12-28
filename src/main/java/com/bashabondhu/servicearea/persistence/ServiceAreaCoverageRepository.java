package com.bashabondhu.servicearea.persistence;

import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceAreaCoverageRepository extends MongoRepository<ServiceAreaCoverage, UUID> {
    List<ServiceAreaCoverage> findAllByOrderByUpdatedAtDesc();
    List<ServiceAreaCoverage> findByManagerId(UUID managerId);
    List<ServiceAreaCoverage> findByLocationIdIn(Collection<UUID> locationIds);
    Optional<ServiceAreaCoverage> findByLocationId(UUID locationId);
}
