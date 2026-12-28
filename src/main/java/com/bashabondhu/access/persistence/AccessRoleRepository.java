package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.AccessRole;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;

public interface AccessRoleRepository extends MongoRepository<AccessRole, UUID> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
