package com.bashabondhu.commission.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Document(collection = "commission_rules")
@CompoundIndexes({
        @CompoundIndex(name = "uk_commission_scope_version", def = "{'scope': 1, 'scope_target_key': 1, 'effective_from': 1}", unique = true),
        @CompoundIndex(name = "ix_commission_rule_lookup", def = "{'scope': 1, 'scope_target_id': 1, 'effective_from': 1}")
})
public class CommissionRule {
    @Id private UUID id;
    private CommissionScope scope;
    @Field("scope_target_id") private UUID scopeTargetId;
    @Field("scope_target_key") private String scopeTargetKey;
    @Field("rate_percent") private BigDecimal ratePercent;
    @Field("effective_from") @Indexed(name = "ix_commission_rule_effective") private LocalDate effectiveFrom;
    @Field("created_by") private UUID createdBy;
    private String reason;
    @Field("created_at") private Instant createdAt;

    protected CommissionRule() {}

    public CommissionRule(CommissionScope scope, UUID target, BigDecimal rate, LocalDate effectiveFrom, UUID actor, String reason) {
        if (scope == CommissionScope.PLATFORM && target != null)
            throw new IllegalArgumentException("Platform rules cannot target a service or provider.");
        if (scope != CommissionScope.PLATFORM && target == null)
            throw new IllegalArgumentException("Service and provider rules require a target.");
        if (rate == null || rate.signum() < 0 || rate.compareTo(new BigDecimal("100")) > 0)
            throw new IllegalArgumentException("Commission rate must be between 0 and 100 percent.");
        this.id = UUID.randomUUID();
        this.scope = scope;
        this.scopeTargetId = target;
        this.scopeTargetKey = target == null ? "PLATFORM" : target.toString();
        this.ratePercent = rate;
        this.effectiveFrom = effectiveFrom;
        this.createdBy = actor;
        this.reason = reason.trim();
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public CommissionScope getScope() { return scope; }
    public UUID getScopeTargetId() { return scopeTargetId; }
    public BigDecimal getRatePercent() { return ratePercent; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public UUID getCreatedBy() { return createdBy; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
