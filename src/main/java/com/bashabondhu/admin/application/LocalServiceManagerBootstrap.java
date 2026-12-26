package com.bashabondhu.admin.application;

import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.persistence.LocationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Creates one local Service Manager demo account when explicitly enabled. */
@Component
@ConditionalOnProperty(prefix = "app.bootstrap-service-manager", name = "enabled", havingValue = "true")
public class LocalServiceManagerBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final ManagerProfileRepository profiles;
    private final ServiceCategoryRepository categories;
    private final LocationRepository locations;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public LocalServiceManagerBootstrap(UserAccountRepository users, ManagerProfileRepository profiles,
            ServiceCategoryRepository categories, LocationRepository locations, PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-service-manager.email:}") String email,
            @Value("${app.bootstrap-service-manager.password:}") String password) {
        this.users = users; this.profiles = profiles; this.categories = categories; this.locations = locations;
        this.passwordEncoder = passwordEncoder; this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password == null || password.length() < 12 || password.length() > 72) {
            throw new IllegalStateException("Local Service Manager bootstrap requires an email and a password between 12 and 72 characters.");
        }
        var existing = users.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.SERVICE_MANAGER) {
                throw new IllegalStateException("Bootstrap email already belongs to a non-manager account; no role was changed.");
            }
            var profile = profiles.findById(existing.get().getId());
            if (profile.isEmpty()) {
                throw new IllegalStateException("The existing manager has no manager profile. Add assignments in Admin before using this account.");
            }
            // This bootstrap is explicitly enabled only for the local demo account. Preserve
            // administrator-assigned regions and categories, while upgrading the demo's legacy
            // permission set to match the current Service Manager workspace.
            if (profile.get().addMissingPermissions(Set.of(ManagerPermission.values()))) {
                profiles.save(profile.get());
            }
            return;
        }

        Set<String> categorySlugs = categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc()
                .stream().map(item -> item.getSlug()).collect(Collectors.toSet());
        Set<String> regions = locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION)
                .stream().map(item -> item.getCode().toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
        UserAccount manager = new UserAccount("BashaBondhu Demo Manager", email, null,
                passwordEncoder.encode(password), Role.SERVICE_MANAGER);
        manager.setStatus(AccountStatus.ACTIVE);
        manager.setEmailVerified(true);
        manager = users.saveAndFlush(manager);
        profiles.save(new ManagerProfile(manager.getId(), categorySlugs, regions, Set.of(ManagerPermission.values())));
    }
}
