package com.bashabondhu.provider.persistence;

import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.domain.ProviderServiceCapability;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderServiceCapabilityRepository extends JpaRepository<ProviderServiceCapability, UUID> {
    List<ProviderServiceCapability> findByProviderIdOrderByUpdatedAtDesc(UUID providerId);
    List<ProviderServiceCapability> findByProviderIdInAndStatusAndEnabledTrue(
            java.util.Collection<UUID> providerIds, ProviderCapabilityStatus status);
    List<ProviderServiceCapability> findByServiceIdAndStatusAndEnabledTrue(
            UUID serviceId, ProviderCapabilityStatus status);
    List<ProviderServiceCapability> findByStatusOrderByUpdatedAtAsc(ProviderCapabilityStatus status);
    List<ProviderServiceCapability> findByServiceIdInAndStatusAndEnabledTrue(
            java.util.Collection<UUID> serviceIds, ProviderCapabilityStatus status);
    Optional<ProviderServiceCapability> findByProviderIdAndServiceId(UUID providerId, UUID serviceId);
}
