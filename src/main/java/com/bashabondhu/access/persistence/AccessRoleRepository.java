package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.AccessRole;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;
import java.util.Optional;

public interface AccessRoleRepository extends MongoRepository<AccessRole, UUID> {
    Optional<AccessRole> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
