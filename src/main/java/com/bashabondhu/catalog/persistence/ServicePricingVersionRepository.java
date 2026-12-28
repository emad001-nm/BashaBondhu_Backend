package com.bashabondhu.catalog.persistence;

import com.bashabondhu.catalog.domain.ServicePricingVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServicePricingVersionRepository extends MongoRepository<ServicePricingVersion, UUID> {
    boolean existsByServiceIdAndEffectiveFrom(UUID serviceId, LocalDate effectiveFrom);
    List<ServicePricingVersion> findAllByServiceIdInOrderByEffectiveFromDesc(Collection<UUID> serviceIds);
    Page<ServicePricingVersion> findByServiceIdOrderByEffectiveFromDesc(UUID serviceId, Pageable pageable);
    Optional<ServicePricingVersion> findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            UUID serviceId, LocalDate effectiveFrom);
}
