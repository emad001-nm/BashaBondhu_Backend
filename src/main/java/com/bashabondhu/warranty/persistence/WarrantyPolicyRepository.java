package com.bashabondhu.warranty.persistence;

import com.bashabondhu.warranty.domain.WarrantyPolicy;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WarrantyPolicyRepository extends MongoRepository<WarrantyPolicy, UUID> {
    Optional<WarrantyPolicy> findByServiceId(UUID serviceId);
    Optional<WarrantyPolicy> findByServiceIdAndActiveTrueAndEffectiveFromLessThanEqual(UUID serviceId, LocalDate date);
    List<WarrantyPolicy> findAllByServiceIdInAndActiveTrueAndEffectiveFromLessThanEqual(Collection<UUID> serviceIds, LocalDate date);
    long countByActiveTrueAndEffectiveFromLessThanEqual(LocalDate date);
}
