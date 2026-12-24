package com.bashabondhu.admin.application;

import com.bashabondhu.admin.api.*;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

@Service
public class ManagerManagementService {
    private final UserAccountRepository users;
    private final ManagerProfileRepository profiles;
    private final AdminAuditRepository audits;
    private final ServiceCategoryRepository categories;
    private final PasswordEncoder passwordEncoder;
    private final LocationRepository locations;

    public ManagerManagementService(UserAccountRepository users, ManagerProfileRepository profiles,
                                    AdminAuditRepository audits, PasswordEncoder passwordEncoder, LocationRepository locations,
                                    ServiceCategoryRepository categories) {
        this.users = users;
        this.profiles = profiles;
        this.audits = audits;
        this.categories = categories;
        this.passwordEncoder = passwordEncoder;
        this.locations = locations;
    }

    @Transactional(readOnly = true)
    public Page<ManagerView> list(String search, AccountStatus status, Pageable pageable) {
        Specification<UserAccount> spec = (root, query, builder) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(builder.equal(root.get("role"), Role.SERVICE_MANAGER));
            if (status != null) predicates.add(builder.equal(root.get("status"), status));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                var matches = new ArrayList<Predicate>();
                matches.add(builder.like(builder.lower(root.get("fullName")), pattern));
                matches.add(builder.like(builder.lower(root.get("email")), pattern));
                matches.add(builder.like(builder.lower(root.get("phone")), pattern));
                try { matches.add(builder.equal(root.get("id"), UUID.fromString(search.trim()))); }
                catch (IllegalArgumentException ignored) { /* Keep text search active. */ }
                predicates.add(builder.or(matches.toArray(Predicate[]::new)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return users.findAll(spec, pageable).map(user -> toView(user, profiles.findById(user.getId()).orElse(null)));
    }

    @Transactional(readOnly = true)
    public ManagerOptionsView options() {
        return new ManagerOptionsView(categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc().stream()
                .map(category -> category.getSlug()).toList(), locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION)
                .stream().map(location -> new ManagerOptionsView.RegionOption(location.getCode(), location.getName())).toList(),
                Arrays.asList(ManagerPermission.values()));
    }

    @Transactional
    public ManagerView create(UUID actorId, CreateManagerRequest request, String remoteAddress) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account already uses this email address.");
        if (request.phone() != null && !request.phone().isBlank() && users.existsByPhone(request.phone().trim())) {
            throw new ConflictException("An account already uses this phone number.");
        }
        Set<String> categories = validateCategories(request.categorySlugs());
        Set<String> regions = validateRegions(request.regions());
        UserAccount manager = new UserAccount(request.fullName().trim(), email,
                request.phone() == null || request.phone().isBlank() ? null : request.phone().trim(),
                passwordEncoder.encode(request.password()), Role.SERVICE_MANAGER);
        manager.setStatus(AccountStatus.INACTIVE);
        manager = users.saveAndFlush(manager);
        ManagerProfile profile = profiles.save(new ManagerProfile(manager.getId(), categories,
                regions, request.permissions()));
        audits.save(new AdminAuditRecord(actorId, "MANAGER_CREATED", "USER", manager.getId().toString(), null,
                "SERVICE_MANAGER; status=INACTIVE; categories=" + categories + "; regions=" + request.regions()
                        + "; permissions=" + request.permissions(), remoteAddress));
        return toView(manager, profile);
    }

    @Transactional
    public ManagerView updateAssignments(UUID actorId, UUID managerId, UpdateManagerAssignmentsRequest request,
                                         String remoteAddress) {
        UserAccount manager = requireManager(managerId);
        ManagerProfile profile = profiles.findById(managerId)
                .orElseGet(() -> new ManagerProfile(managerId, Set.of(), Set.of(), Set.of()));
        String previous = "categories=" + profile.getCategorySlugs() + "; regions=" + profile.getRegions()
                + "; permissions=" + profile.getPermissions();
        Set<String> categories = validateCategories(request.categorySlugs());
        Set<String> regions = validateRegions(request.regions());
        profile.replaceAssignments(categories, regions, request.permissions());
        profile = profiles.save(profile);
        String next = "categories=" + categories + "; regions=" + regions
                + "; permissions=" + request.permissions();
        audits.save(new AdminAuditRecord(actorId, "MANAGER_ASSIGNMENTS_UPDATED", "USER", managerId.toString(),
                previous, next, remoteAddress));
        return toView(manager, profile);
    }

    private UserAccount requireManager(UUID id) {
        UserAccount manager = users.findById(id).orElseThrow(() -> new NotFoundException("Manager not found."));
        if (manager.getRole() != Role.SERVICE_MANAGER) throw new NotFoundException("Manager not found.");
        return manager;
    }

    private Set<String> validateCategories(Set<String> requested) {
        Set<String> active = categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc().stream()
                .map(category -> category.getSlug()).collect(java.util.stream.Collectors.toSet());
        Set<String> normalized = requested.stream().map(String::trim).filter(value -> !value.isEmpty())
                .collect(java.util.stream.Collectors.toSet());
        if (!active.containsAll(normalized)) throw new ConflictException("One or more selected service categories are unavailable.");
        return normalized;
    }

    private Set<String> validateRegions(Set<String> requested) {
        Set<String> active = locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION).stream()
                .map(location -> location.getCode().toUpperCase()).collect(java.util.stream.Collectors.toSet());
        Set<String> normalized = requested.stream().map(String::trim).filter(value -> !value.isEmpty())
                .map(String::toUpperCase).collect(java.util.stream.Collectors.toSet());
        if (!active.containsAll(normalized)) throw new ConflictException("One or more selected division locations are unavailable.");
        return normalized;
    }

    private ManagerView toView(UserAccount user, ManagerProfile profile) {
        return new ManagerView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getStatus(),
                user.isEmailVerified(), user.getCreatedAt(), profile == null ? Set.of() : Set.copyOf(profile.getCategorySlugs()),
                profile == null ? Set.of() : Set.copyOf(profile.getRegions()),
                profile == null ? Set.of() : Set.copyOf(profile.getPermissions()));
    }
}
