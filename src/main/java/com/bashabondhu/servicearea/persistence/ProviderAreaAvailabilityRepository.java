package com.bashabondhu.servicearea.persistence;

import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderAreaAvailabilityRepository extends MongoRepository<ProviderAreaAvailability, UUID> {
    List<ProviderAreaAvailability> findAllByLocationId(UUID locationId);
    List<ProviderAreaAvailability> findByProviderId(UUID providerId);
    List<ProviderAreaAvailability> findByProviderIdAndAvailableTrue(UUID providerId);
    List<ProviderAreaAvailability> findByProviderIdInAndAvailableTrue(Collection<UUID> providerIds);
    List<ProviderAreaAvailability> findByAvailableTrue();
    List<ProviderAreaAvailability> findByLocationIdInAndAvailableTrue(Collection<UUID> locationIds);
    List<ProviderAreaAvailability> findAllByOrderByUpdatedAtDesc();
    Optional<ProviderAreaAvailability> findByProviderIdAndLocationId(UUID providerId, UUID locationId);
    boolean existsByProviderIdAndLocationId(UUID providerId, UUID locationId);
}
