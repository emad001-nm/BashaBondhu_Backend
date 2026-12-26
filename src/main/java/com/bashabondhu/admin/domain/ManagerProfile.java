package com.bashabondhu.admin.domain;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "manager_profiles")
public class ManagerProfile {
    @Id
    @Column(name = "manager_id", nullable = false)
    private UUID managerId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "manager_category_assignments", joinColumns = @JoinColumn(name = "manager_id"))
    @Column(name = "category_slug", nullable = false, length = 80)
    private Set<String> categorySlugs = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "manager_region_assignments", joinColumns = @JoinColumn(name = "manager_id"))
    @Column(name = "region_code", nullable = false, length = 32)
    private Set<String> regions = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "manager_permissions", joinColumns = @JoinColumn(name = "manager_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission_code", nullable = false, length = 40)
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
