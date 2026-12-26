package com.bashabondhu.workspace.customer;

import com.bashabondhu.auth.domain.AccountStatus;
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

/** Creates a local customer demo account only when explicitly enabled. */
@Component
@ConditionalOnProperty(prefix="app.bootstrap-customer",name="enabled",havingValue="true")
public class LocalCustomerBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public LocalCustomerBootstrap(UserAccountRepository users,PasswordEncoder passwords,
            @Value("${app.bootstrap-customer.email:}") String email,
            @Value("${app.bootstrap-customer.password:}") String password){
        this.users=users;this.passwords=passwords;this.email=email.trim().toLowerCase(Locale.ROOT);this.password=password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args){
        if(email.isBlank()||password==null||password.length()<12||password.length()>72)
            throw new IllegalStateException("Customer demo bootstrap needs an email and password between 12 and 72 characters.");
        UserAccount existing=users.findByEmailIgnoreCase(email).orElse(null);
        if(existing!=null){
            if(existing.getRole()!=Role.CUSTOMER)throw new IllegalStateException("Customer demo email already belongs to another role; no account was changed.");
            return;
        }
        UserAccount customer=new UserAccount("BashaBondhu Demo Customer",email,null,passwords.encode(password),Role.CUSTOMER);
        customer.setStatus(AccountStatus.ACTIVE);customer.setEmailVerified(true);users.save(customer);
    }
}
