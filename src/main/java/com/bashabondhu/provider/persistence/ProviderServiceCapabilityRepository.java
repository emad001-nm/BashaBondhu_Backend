package com.bashabondhu.provider.persistence;

import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.domain.ProviderServiceCapability;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderServiceCapabilityRepository extends MongoRepository<ProviderServiceCapability, UUID> {
    List<ProviderServiceCapability> findByProviderIdOrderByUpdatedAtDesc(UUID providerId);
    List<ProviderServiceCapability> findByProviderIdInAndStatusAndEnabledTrue(
            Collection<UUID> providerIds, ProviderCapabilityStatus status);
    List<ProviderServiceCapability> findByServiceIdAndStatusAndEnabledTrue(
            UUID serviceId, ProviderCapabilityStatus status);
    List<ProviderServiceCapability> findByStatusOrderByUpdatedAtAsc(ProviderCapabilityStatus status);
    List<ProviderServiceCapability> findByServiceIdInAndStatusAndEnabledTrue(
            Collection<UUID> serviceIds, ProviderCapabilityStatus status);
    Optional<ProviderServiceCapability> findByProviderIdAndServiceId(UUID providerId, UUID serviceId);
}
