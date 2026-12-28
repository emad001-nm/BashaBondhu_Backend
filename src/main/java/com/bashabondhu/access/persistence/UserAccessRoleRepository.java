package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.UserAccessRole;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface UserAccessRoleRepository extends MongoRepository<UserAccessRole, UUID>, UserAccessRoleRepositoryCustom {
    List<UserAccessRole> findByUserIdOrderByAssignedAtDesc(UUID userId);
    boolean existsByUserIdAndRoleId(UUID userId, UUID roleId);
    void deleteByUserIdAndRoleId(UUID userId, UUID roleId);
    boolean existsByRoleId(UUID roleId);
    long countByRoleId(UUID roleId);
}
