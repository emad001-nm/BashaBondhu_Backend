package com.bashabondhu.promotion.domain;

import jakarta.persistence.*;import java.math.BigDecimal;import java.time.Instant;import java.time.LocalDate;import java.util.*;
@Entity @Table(name="promotions",indexes={@Index(name="ix_promotion_active_expiry",columnList="active,expires_on")},uniqueConstraints=@UniqueConstraint(name="uk_promotion_code",columnNames="code"))
public class Promotion{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(nullable=false,unique=true,length=40)private String code;
 @Column(nullable=false,length=120)private String name;
 @Column(length=1000)private String description;
 @Enumerated(EnumType.STRING)@Column(name="discount_type",nullable=false,length=20)private DiscountType discountType;
 @Column(name="discount_amount",nullable=false,precision=12,scale=2)private BigDecimal discountAmount;
 @Column(name="minimum_booking_value",nullable=false,precision=12,scale=2)private BigDecimal minimumBookingValue;
 @Column(name="maximum_discount",precision=12,scale=2)private BigDecimal maximumDiscount;
 @Column(name="usage_limit")private Integer usageLimit;
 @Column(name="usage_count",nullable=false)private int usageCount;
 @Column(name="starts_on",nullable=false)private LocalDate startsOn;
 @Column(name="expires_on",nullable=false)private LocalDate expiresOn;
 @ElementCollection(fetch=FetchType.EAGER)@CollectionTable(name="promotion_eligible_services",joinColumns=@JoinColumn(name="promotion_id"))@Column(name="service_id",nullable=false)private Set<UUID> eligibleServiceIds=new LinkedHashSet<>();
 @ElementCollection(fetch=FetchType.EAGER)@CollectionTable(name="promotion_eligible_locations",joinColumns=@JoinColumn(name="promotion_id"))@Column(name="location_id",nullable=false)private Set<UUID> eligibleLocationIds=new LinkedHashSet<>();
 @Column(nullable=false)private boolean active;
 @Column(name="created_by",nullable=false)private UUID createdBy;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected Promotion(){}
 public Promotion(String code,String name,String description,DiscountType type,BigDecimal amount,BigDecimal minimum,BigDecimal maximum,Integer limit,LocalDate starts,LocalDate expires,Set<UUID> serviceIds,Set<UUID> locationIds,boolean active,UUID actor){this.code=normalizeCode(code);update(name,description,type,amount,minimum,maximum,limit,starts,expires,serviceIds,locationIds,active);createdBy=actor;}
 public void update(String name,String description,DiscountType type,BigDecimal amount,BigDecimal minimum,BigDecimal maximum,Integer limit,LocalDate starts,LocalDate expires,Set<UUID> serviceIds,Set<UUID> locationIds,boolean active){if(name==null||name.isBlank()||name.length()>120)throw new IllegalArgumentException("Promotion name is required and must be 120 characters or fewer.");if(type==null||amount==null||minimum==null||minimum.signum()<0)throw new IllegalArgumentException("Discount type, amount and a non-negative minimum booking value are required.");if(type==DiscountType.FIXED_AMOUNT&&(amount.signum()<=0||maximum!=null))throw new IllegalArgumentException("A fixed discount must be positive and cannot have a maximum discount cap.");if(type==DiscountType.PERCENTAGE&&(amount.signum()<=0||amount.compareTo(BigDecimal.valueOf(100))>0))throw new IllegalArgumentException("Percentage discount must be greater than zero and no more than 100.");if(maximum!=null&&maximum.signum()<=0)throw new IllegalArgumentException("Maximum discount must be positive.");if(limit!=null&&limit<1)throw new IllegalArgumentException("Usage limit must be positive.");if(starts==null||expires==null||expires.isBefore(starts))throw new IllegalArgumentException("Expiry date must be on or after the start date.");if(limit!=null&&limit<usageCount)throw new IllegalArgumentException("Usage limit cannot be lower than current usage.");this.name=name.trim();this.description=description==null?null:description.trim();discountType=type;discountAmount=amount;minimumBookingValue=minimum;maximumDiscount=maximum;usageLimit=limit;startsOn=starts;expiresOn=expires;eligibleServiceIds=serviceIds==null?new LinkedHashSet<>():new LinkedHashSet<>(serviceIds);eligibleLocationIds=locationIds==null?new LinkedHashSet<>():new LinkedHashSet<>(locationIds);this.active=active;updatedAt=Instant.now();}
 public void setActive(boolean active){this.active=active;updatedAt=Instant.now();}
 private static String normalizeCode(String code){if(code==null||!code.trim().matches("[A-Za-z0-9_-]{3,40}"))throw new IllegalArgumentException("Coupon code must be 3 to 40 letters, numbers, underscores or hyphens.");return code.trim().toUpperCase(Locale.ROOT);}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}
 public UUID getId(){return id;}public String getCode(){return code;}public String getName(){return name;}public String getDescription(){return description;}public DiscountType getDiscountType(){return discountType;}public BigDecimal getDiscountAmount(){return discountAmount;}public BigDecimal getMinimumBookingValue(){return minimumBookingValue;}public BigDecimal getMaximumDiscount(){return maximumDiscount;}public Integer getUsageLimit(){return usageLimit;}public int getUsageCount(){return usageCount;}public LocalDate getStartsOn(){return startsOn;}public LocalDate getExpiresOn(){return expiresOn;}public Set<UUID> getEligibleServiceIds(){return Collections.unmodifiableSet(eligibleServiceIds);}public Set<UUID> getEligibleLocationIds(){return Collections.unmodifiableSet(eligibleLocationIds);}public boolean isActive(){return active;}public UUID getCreatedBy(){return createdBy;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
