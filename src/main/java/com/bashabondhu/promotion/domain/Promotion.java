package com.bashabondhu.promotion.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Document(collection = "promotions")
@CompoundIndex(name = "ix_promotion_active_expiry", def = "{'active': 1, 'expires_on': 1}")
public class Promotion {
    @Id private UUID id;
    @Indexed(unique = true) private String code;
    private String name;
    private String description;
    @Field("discount_type") private DiscountType discountType;
    @Field("discount_amount") private BigDecimal discountAmount;
    @Field("minimum_booking_value") private BigDecimal minimumBookingValue;
    @Field("maximum_discount") private BigDecimal maximumDiscount;
    @Field("usage_limit") private Integer usageLimit;
    @Field("usage_count") private int usageCount;
    @Field("starts_on") private LocalDate startsOn;
    @Field("expires_on") private LocalDate expiresOn;
    @Field("eligible_service_ids") private Set<UUID> eligibleServiceIds = new LinkedHashSet<>();
    @Field("eligible_location_ids") private Set<UUID> eligibleLocationIds = new LinkedHashSet<>();
    private boolean active;
    @Field("created_by") private UUID createdBy;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected Promotion() {}

    public Promotion(String code, String name, String description, DiscountType type, BigDecimal amount,
                     BigDecimal minimum, BigDecimal maximum, Integer limit, LocalDate starts, LocalDate expires,
                     Set<UUID> serviceIds, Set<UUID> locationIds, boolean active, UUID actor) {
        this.id = UUID.randomUUID();
        this.code = normalizeCode(code);
        update(name, description, type, amount, minimum, maximum, limit, starts, expires, serviceIds, locationIds, active);
        this.createdBy = actor;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void update(String name, String description, DiscountType type, BigDecimal amount, BigDecimal minimum,
                       BigDecimal maximum, Integer limit, LocalDate starts, LocalDate expires,
                       Set<UUID> serviceIds, Set<UUID> locationIds, boolean active) {
        if (name == null || name.isBlank() || name.length() > 120)
            throw new IllegalArgumentException("Promotion name is required and must be 120 characters or fewer.");
        if (type == null || amount == null || minimum == null || minimum.signum() < 0)
            throw new IllegalArgumentException("Discount type, amount and a non-negative minimum booking value are required.");
        if (type == DiscountType.FIXED_AMOUNT && (amount.signum() <= 0 || maximum != null))
            throw new IllegalArgumentException("A fixed discount must be positive and cannot have a maximum discount cap.");
        if (type == DiscountType.PERCENTAGE && (amount.signum() <= 0 || amount.compareTo(BigDecimal.valueOf(100)) > 0))
            throw new IllegalArgumentException("Percentage discount must be greater than zero and no more than 100.");
        if (maximum != null && maximum.signum() <= 0)
            throw new IllegalArgumentException("Maximum discount must be positive.");
        if (limit != null && limit < 1)
            throw new IllegalArgumentException("Usage limit must be positive.");
        if (starts == null || expires == null || expires.isBefore(starts))
            throw new IllegalArgumentException("Expiry date must be on or after the start date.");
        if (limit != null && limit < usageCount)
            throw new IllegalArgumentException("Usage limit cannot be lower than current usage.");
        this.name = name.trim();
        this.description = description == null ? null : description.trim();
        this.discountType = type;
        this.discountAmount = amount;
        this.minimumBookingValue = minimum;
        this.maximumDiscount = maximum;
        this.usageLimit = limit;
        this.startsOn = starts;
        this.expiresOn = expires;
        this.eligibleServiceIds = serviceIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(serviceIds);
        this.eligibleLocationIds = locationIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(locationIds);
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public void setActive(boolean active) {
        this.active = active;
        this.updatedAt = Instant.now();
    }

    private static String normalizeCode(String code) {
        if (code == null || !code.trim().matches("[A-Za-z0-9_-]{3,40}"))
            throw new IllegalArgumentException("Coupon code must be 3 to 40 letters, numbers, underscores or hyphens.");
        return code.trim().toUpperCase(Locale.ROOT);
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public DiscountType getDiscountType() { return discountType; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getMinimumBookingValue() { return minimumBookingValue; }
    public BigDecimal getMaximumDiscount() { return maximumDiscount; }
    public Integer getUsageLimit() { return usageLimit; }
    public int getUsageCount() { return usageCount; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public Set<UUID> getEligibleServiceIds() { return Collections.unmodifiableSet(eligibleServiceIds); }
    public Set<UUID> getEligibleLocationIds() { return Collections.unmodifiableSet(eligibleLocationIds); }
    public boolean isActive() { return active; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
