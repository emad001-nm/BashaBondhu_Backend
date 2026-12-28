package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.AccessPermission;
import java.util.List;
import java.util.UUID;

public interface UserAccessRoleRepositoryCustom {
    List<AccessPermission> findPermissionsByUserId(UUID userId);
}
