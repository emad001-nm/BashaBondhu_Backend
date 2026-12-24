package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.AccessRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AccessRoleRepository extends JpaRepository<AccessRole, UUID> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
