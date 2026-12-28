package com.bashabondhu.servicearea.persistence;

import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderAreaAvailabilityRepository extends JpaRepository<ProviderAreaAvailability, UUID> {
    List<ProviderAreaAvailability> findAllByLocationId(UUID locationId);
    List<ProviderAreaAvailability> findByProviderId(UUID providerId);
    List<ProviderAreaAvailability> findByProviderIdAndAvailableTrue(UUID providerId);
    List<ProviderAreaAvailability> findByProviderIdInAndAvailableTrue(java.util.Collection<UUID> providerIds);
    List<ProviderAreaAvailability> findByAvailableTrue();
    List<ProviderAreaAvailability> findByLocationIdInAndAvailableTrue(java.util.Collection<UUID> locationIds);
    List<ProviderAreaAvailability> findAllByOrderByUpdatedAtDesc();
    Optional<ProviderAreaAvailability> findByProviderIdAndLocationId(UUID providerId, UUID locationId);
    boolean existsByProviderIdAndLocationId(UUID providerId, UUID locationId);
}
