package com.bashabondhu.provider.persistence;

import com.bashabondhu.provider.domain.ProviderPublicProfile;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;

public interface ProviderPublicProfileRepository extends MongoRepository<ProviderPublicProfile, UUID> {
}
