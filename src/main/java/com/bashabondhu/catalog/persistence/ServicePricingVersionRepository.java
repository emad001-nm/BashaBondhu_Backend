package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServicePricingVersion;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicePricingVersionRepository extends JpaRepository<ServicePricingVersion, UUID> {
    boolean existsByServiceIdAndEffectiveFrom(UUID serviceId, LocalDate effectiveFrom);
    List<ServicePricingVersion> findAllByServiceIdInOrderByEffectiveFromDesc(Collection<UUID> serviceIds);
    Page<ServicePricingVersion> findByServiceIdOrderByEffectiveFromDesc(UUID serviceId, Pageable pageable);
    java.util.Optional<ServicePricingVersion> findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            UUID serviceId, LocalDate effectiveFrom);
}
