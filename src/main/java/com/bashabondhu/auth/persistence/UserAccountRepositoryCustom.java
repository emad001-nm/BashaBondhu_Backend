package com.bashabondhu.auth.persistence;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface UserAccountRepositoryCustom {
    record RoleStatusCountRow(Role role, AccountStatus status, long total) {}
    record MonthlyRegistrationRow(int yearMonth, long countValue) {}

    List<RoleStatusCountRow> aggregateRoleStatusCounts();
    List<MonthlyRegistrationRow> aggregateRegistrationTrend(Instant fromDate);
    Page<UserAccount> search(String query, Role role, AccountStatus status, Pageable pageable);
    Set<UUID> findMatchingIds(Role role, String query, int limit);
    Set<UUID> findIdsByRoleAndStatus(Role role, AccountStatus status);
}
