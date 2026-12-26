package com.bashabondhu.workspace.regional_operator;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adds a local demo operator only when local bootstrap is explicitly enabled. */
@Component
@ConditionalOnProperty(prefix="app.bootstrap-regional-operator",name="enabled",havingValue="true")
public class LocalRegionalOperatorBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final LocationRepository locations;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public LocalRegionalOperatorBootstrap(UserAccountRepository users,LocationRepository locations,PasswordEncoder passwords,
            @Value("${app.bootstrap-regional-operator.email:}") String email,
            @Value("${app.bootstrap-regional-operator.password:}") String password){
        this.users=users;this.locations=locations;this.passwords=passwords;this.email=email.trim().toLowerCase(Locale.ROOT);this.password=password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args){
        if(email.isBlank()||password==null||password.length()<12||password.length()>72)
            throw new IllegalStateException("Regional Operator demo bootstrap needs an email and password between 12 and 72 characters.");
        UserAccount operator=users.findByEmailIgnoreCase(email).orElse(null);
        if(operator==null){
            operator=new UserAccount("BashaBondhu Demo Regional Operator",email,null,passwords.encode(password),Role.REGIONAL_OPERATOR);
            operator.setStatus(AccountStatus.ACTIVE);operator.setEmailVerified(true);operator=users.saveAndFlush(operator);
        }else if(operator.getRole()!=Role.REGIONAL_OPERATOR){
            throw new IllegalStateException("Regional Operator demo email already belongs to another role; no account was changed.");
        }
        final var operatorId=operator.getId();
        var ownAssignment=locations.findAllByOrderByLevelAscNameAsc().stream()
                .anyMatch(location->operatorId.equals(location.getRegionalOperatorId()));
        if(ownAssignment)return;
        LocationNode dhaka=locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION).stream()
                .filter(location->"dhaka".equalsIgnoreCase(location.getName())||"dhaka".equalsIgnoreCase(location.getCode()))
                .findFirst().orElse(null);
        if(dhaka!=null&&dhaka.getRegionalOperatorId()==null){
            dhaka.update(dhaka.getName(),dhaka.getCode(),operatorId);locations.save(dhaka);
        }
    }
}
