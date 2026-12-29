package com.bashabondhu.auth.persistence;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends MongoRepository<UserAccount, UUID>, UserAccountRepositoryCustom {
    interface MonthlyRegistration { Number getYearMonth(); Long getCountValue(); }
    interface RoleStatusCount { Role getRole(); AccountStatus getStatus(); Long getTotal(); }

    default List<RoleStatusCount> roleStatusCounts() {
        return aggregateRoleStatusCounts().stream()
                .<RoleStatusCount>map(row -> new RoleStatusCount() {
                    @Override public Role getRole() { return row.role(); }
                    @Override public AccountStatus getStatus() { return row.status(); }
                    @Override public Long getTotal() { return row.total(); }
                })
                .toList();
    }

    default List<MonthlyRegistration> registrationTrend(LocalDateTime fromDate) {
        return registrationTrend(fromDate.toInstant(ZoneOffset.UTC));
    }

    default List<MonthlyRegistration> registrationTrend(Instant fromDate) {
        return aggregateRegistrationTrend(fromDate).stream()
                .<MonthlyRegistration>map(row -> new MonthlyRegistration() {
                    @Override public Number getYearMonth() { return row.yearMonth(); }
                    @Override public Long getCountValue() { return row.countValue(); }
                })
                .toList();
    }

    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    long countByRole(Role role);
    long countByRoleAndStatus(Role role, AccountStatus status);
    long countByStatus(AccountStatus status);
    List<UserAccount> findByRoleAndStatusOrderByFullNameAsc(Role role, AccountStatus status);
    @Query("{ 'created_at': { '$gte': ?0, '$lt': ?1 } }")
    List<UserAccount> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
