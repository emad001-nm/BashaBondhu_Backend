package com.bashabondhu.commission.domain;

import jakarta.persistence.*;import java.math.BigDecimal;import java.time.Instant;import java.time.LocalDate;import java.util.UUID;
@Entity @Table(name="commission_rules",uniqueConstraints=@UniqueConstraint(name="uk_commission_scope_version",columnNames={"scope","scope_target_key","effective_from"}),indexes={@Index(name="ix_commission_rule_lookup",columnList="scope,scope_target_id,effective_from"),@Index(name="ix_commission_rule_effective",columnList="effective_from")})
public class CommissionRule{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=16)private CommissionScope scope;
 @Column(name="scope_target_id")private UUID scopeTargetId;
 @Column(name="scope_target_key",nullable=false,length=40)private String scopeTargetKey;
 @Column(name="rate_percent",nullable=false,precision=6,scale=3)private BigDecimal ratePercent;
 @Column(name="effective_from",nullable=false)private LocalDate effectiveFrom;
 @Column(name="created_by",nullable=false)private UUID createdBy;
 @Column(nullable=false,length=500)private String reason;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 protected CommissionRule(){}
 public CommissionRule(CommissionScope scope,UUID target,BigDecimal rate,LocalDate effectiveFrom,UUID actor,String reason){if(scope==CommissionScope.PLATFORM&&target!=null)throw new IllegalArgumentException("Platform rules cannot target a service or provider.");if(scope!=CommissionScope.PLATFORM&&target==null)throw new IllegalArgumentException("Service and provider rules require a target.");if(rate==null||rate.signum()<0||rate.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException("Commission rate must be between 0 and 100 percent.");this.scope=scope;scopeTargetId=target;scopeTargetKey=target==null?"PLATFORM":target.toString();ratePercent=rate;this.effectiveFrom=effectiveFrom;createdBy=actor;this.reason=reason.trim();createdAt=Instant.now();}
 public UUID getId(){return id;}public CommissionScope getScope(){return scope;}public UUID getScopeTargetId(){return scopeTargetId;}public BigDecimal getRatePercent(){return ratePercent;}public LocalDate getEffectiveFrom(){return effectiveFrom;}public UUID getCreatedBy(){return createdBy;}public String getReason(){return reason;}public Instant getCreatedAt(){return createdAt;}
}
