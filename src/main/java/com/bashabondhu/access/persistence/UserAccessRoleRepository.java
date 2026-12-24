package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.UserAccessRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface UserAccessRoleRepository extends JpaRepository<UserAccessRole, UUID> {
    List<UserAccessRole> findByUser_IdOrderByAssignedAtDesc(UUID userId);
    boolean existsByUser_IdAndRole_Id(UUID userId, UUID roleId);
    void deleteByUser_IdAndRole_Id(UUID userId, UUID roleId);
    boolean existsByRole_Id(UUID roleId);
    long countByRole_Id(UUID roleId);
    @Query("select distinct p from UserAccessRole a join a.role r join r.permissions p where a.user.id = :userId")
    List<com.bashabondhu.access.domain.AccessPermission> findPermissionsByUserId(@Param("userId") UUID userId);
}
