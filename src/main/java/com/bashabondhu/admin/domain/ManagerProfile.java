package com.bashabondhu.admin.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Document(collection = "manager_profiles")
public class ManagerProfile {
    @Id
    private UUID managerId;

    @Field("category_slugs")
    private Set<String> categorySlugs = new LinkedHashSet<>();

    private Set<String> regions = new LinkedHashSet<>();

    private Set<ManagerPermission> permissions = new LinkedHashSet<>();

    protected ManagerProfile() {}

    public ManagerProfile(UUID managerId, Set<String> categorySlugs, Set<String> regions,
                          Set<ManagerPermission> permissions) {
        this.managerId = managerId;
        replaceAssignments(categorySlugs, regions, permissions);
    }

    public void replaceAssignments(Set<String> categorySlugs, Set<String> regions,
                                   Set<ManagerPermission> permissions) {
        this.categorySlugs = new LinkedHashSet<>(categorySlugs);
        this.regions = new LinkedHashSet<>(regions);
        this.permissions = new LinkedHashSet<>(permissions);
    }

    public boolean addMissingPermissions(Set<ManagerPermission> permissionsToGrant) {
        return permissions.addAll(permissionsToGrant);
    }

    public UUID getManagerId() { return managerId; }
    public Set<String> getCategorySlugs() { return categorySlugs; }
    public Set<String> getRegions() { return regions; }
    public Set<ManagerPermission> getPermissions() { return permissions; }
}
