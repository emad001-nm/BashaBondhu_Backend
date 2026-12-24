package com.bashabondhu.auth.persistence;

import com.bashabondhu.auth.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID>, JpaSpecificationExecutor<UserAccount> {
    interface MonthlyRegistration { String getLabel(); Long getValue(); }

    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    long countByRole(Role role);
    long countByRoleAndStatus(Role role, AccountStatus status);
    long countByStatus(AccountStatus status);
    List<UserAccount> findByRoleAndStatusOrderByFullNameAsc(Role role, AccountStatus status);

    @Query(value = "SELECT DATE_FORMAT(created_at, '%Y-%m') AS label, COUNT(*) AS value " +
            "FROM users WHERE created_at >= :fromDate GROUP BY DATE_FORMAT(created_at, '%Y-%m') ORDER BY label",
            nativeQuery = true)
    List<MonthlyRegistration> registrationTrend(@Param("fromDate") LocalDateTime fromDate);
}
