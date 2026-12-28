package com.bashabondhu.commission.persistence;

import com.bashabondhu.commission.domain.CommissionRule;
import com.bashabondhu.commission.domain.CommissionScope;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommissionRuleRepository extends MongoRepository<CommissionRule, UUID> {
    boolean existsByScopeAndScopeTargetIdAndEffectiveFrom(CommissionScope scope, UUID target, LocalDate effectiveFrom);
    List<CommissionRule> findAllByOrderByEffectiveFromDescCreatedAtDesc();
    Optional<CommissionRule> findFirstByScopeAndScopeTargetIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescCreatedAtDesc(
            CommissionScope scope, UUID target, LocalDate date);
}
