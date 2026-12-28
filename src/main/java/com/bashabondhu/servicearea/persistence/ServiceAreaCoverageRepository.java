package com.bashabondhu.servicearea.persistence;

import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceAreaCoverageRepository extends JpaRepository<ServiceAreaCoverage, UUID> {
    List<ServiceAreaCoverage> findAllByOrderByUpdatedAtDesc();
    List<ServiceAreaCoverage> findByManagerId(UUID managerId);
    List<ServiceAreaCoverage> findByLocationIdIn(java.util.Collection<UUID> locationIds);
    Optional<ServiceAreaCoverage> findByLocationId(UUID locationId);
}
