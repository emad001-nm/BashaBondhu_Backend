package com.bashabondhu.provider.application;

import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates a local demo provider account only when explicitly enabled in local config. */
@Component
@ConditionalOnProperty(prefix = "app.bootstrap-provider", name = "enabled", havingValue = "true")
public class LocalProviderBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public LocalProviderBootstrap(UserAccountRepository users, PasswordEncoder passwordEncoder,
                                  @Value("${app.bootstrap-provider.email:}") String email,
                                  @Value("${app.bootstrap-provider.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password == null || password.length() < 12 || password.length() > 72) {
            throw new IllegalStateException("Local provider bootstrap requires an email and a password between 12 and 72 characters.");
        }
        var existing = users.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.PROVIDER) {
                throw new IllegalStateException("Bootstrap email already belongs to a non-provider account; no role was changed.");
            }
            return;
        }
        UserAccount provider = new UserAccount("BashaBondhu Demo Provider", email, null,
                passwordEncoder.encode(password), Role.PROVIDER);
        provider.setEmailVerified(true);
        users.save(provider);
    }
}
