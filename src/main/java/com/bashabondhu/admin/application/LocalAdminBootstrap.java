package com.bashabondhu.admin.application;

import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Creates a local development administrator only when explicitly enabled in local config. */
@Component
@ConditionalOnProperty(prefix = "app.bootstrap-admin", name = "enabled", havingValue = "true")
public class LocalAdminBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public LocalAdminBootstrap(UserAccountRepository users, PasswordEncoder passwordEncoder,
                               @Value("${app.bootstrap-admin.email:}") String email,
                               @Value("${app.bootstrap-admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password == null || password.length() < 8) {
            throw new IllegalStateException("Local admin bootstrap requires an email and a password of at least 8 characters.");
        }
        var existing = users.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException("Bootstrap email already belongs to a non-admin account; no role was changed.");
            }
            return;
        }
        UserAccount admin = new UserAccount("BashaBondhu Admin", email, null,
                passwordEncoder.encode(password), Role.ADMIN);
        admin.setEmailVerified(true);
        users.save(admin);
    }
}
