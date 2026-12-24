package com.bashabondhu.warranty.domain;

import jakarta.persistence.*;import java.time.Instant;import java.time.LocalDate;import java.util.UUID;
@Entity @Table(name="warranty_policies",indexes=@Index(name="ix_warranty_policy_active_date",columnList="active,effective_from"),uniqueConstraints=@UniqueConstraint(name="uk_warranty_policy_service",columnNames="service_id"))
public class WarrantyPolicy{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="service_id",nullable=false,unique=true)private UUID serviceId;
 @Column(name="duration_days",nullable=false)private int durationDays;
 @Column(name="terms",nullable=false,length=3000)private String terms;
 @Column(name="effective_from",nullable=false)private LocalDate effectiveFrom;
 @Column(nullable=false)private boolean active;
 @Column(name="created_by",nullable=false)private UUID createdBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected WarrantyPolicy(){}
 public WarrantyPolicy(UUID serviceId,int durationDays,String terms,LocalDate effectiveFrom,boolean active,UUID actor){update(durationDays,terms,effectiveFrom,active);this.serviceId=serviceId;createdBy=actor;}
 public void update(int days,String terms,LocalDate from,boolean active){if(days<1||days>3650)throw new IllegalArgumentException("Warranty duration must be between 1 and 3650 days.");if(terms==null||terms.isBlank()||terms.length()>3000)throw new IllegalArgumentException("Warranty terms are required and must be 3000 characters or fewer.");if(from==null)throw new IllegalArgumentException("Warranty effective date is required.");durationDays=days;this.terms=terms.trim();effectiveFrom=from;this.active=active;updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public UUID getServiceId(){return serviceId;}public int getDurationDays(){return durationDays;}public String getTerms(){return terms;}public LocalDate getEffectiveFrom(){return effectiveFrom;}public boolean isActive(){return active;}public UUID getCreatedBy(){return createdBy;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
