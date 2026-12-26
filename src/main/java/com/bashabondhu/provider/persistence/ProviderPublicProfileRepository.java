package com.bashabondhu.provider.persistence;

import com.bashabondhu.provider.domain.ProviderPublicProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProviderPublicProfileRepository extends JpaRepository<ProviderPublicProfile, UUID> {
}
