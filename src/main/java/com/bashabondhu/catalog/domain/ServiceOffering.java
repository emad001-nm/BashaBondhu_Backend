package com.bashabondhu.catalog.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "services", indexes = {
        @Index(name = "ix_services_category_active", columnList = "category_slug, active"),
        @Index(name = "ix_services_active_name", columnList = "active, name")
})
public class ServiceOffering {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "category_slug", nullable = false, length = 80)
    private String categorySlug;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, unique = true, length = 140)
    private String slug;
    @Column(nullable = false, length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_method", nullable = false, length = 32)
    private PricingMethod pricingMethod;
    @Column(name = "starting_price", precision = 12, scale = 2)
    private BigDecimal startingPrice;
    @Column(name = "estimated_minutes")
    private Integer estimatedMinutes;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ServiceOffering() {}

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public String getCategorySlug() { return categorySlug; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public PricingMethod getPricingMethod() { return pricingMethod; }
    public BigDecimal getStartingPrice() { return startingPrice; }
    public Integer getEstimatedMinutes() { return estimatedMinutes; }
}
