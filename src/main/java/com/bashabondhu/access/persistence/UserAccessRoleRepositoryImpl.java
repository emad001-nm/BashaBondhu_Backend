package com.bashabondhu.access.persistence;

import com.bashabondhu.access.domain.AccessPermission;
import com.bashabondhu.access.domain.AccessRole;
import com.bashabondhu.access.domain.UserAccessRole;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class UserAccessRoleRepositoryImpl implements UserAccessRoleRepositoryCustom {
    private final MongoTemplate mongo;

    public UserAccessRoleRepositoryImpl(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<AccessPermission> findPermissionsByUserId(UUID userId) {
        if (userId == null) return List.of();
        Query assignmentQuery = new Query(Criteria.where("user_id").is(userId));
        assignmentQuery.fields().include("role_id");
        List<UUID> roleIds = mongo.find(assignmentQuery, UserAccessRole.class).stream()
                .map(UserAccessRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) return List.of();
        Query roleQuery = new Query(Criteria.where("_id").in(roleIds));
        roleQuery.fields().include("permissions");
        Set<AccessPermission> permissions = new LinkedHashSet<>();
        for (AccessRole role : mongo.find(roleQuery, AccessRole.class)) {
            permissions.addAll(role.getPermissions());
        }
        return List.copyOf(permissions);
    }
}
