package com.bashabondhu.catalog.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.Locale;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Check;

@Entity
@Check(constraints = "(starting_price IS NULL OR starting_price >= 0) AND (estimated_minutes IS NULL OR estimated_minutes > 0)")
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
    @ElementCollection
    @CollectionTable(name = "service_included_tasks", joinColumns = @JoinColumn(name = "service_id"))
    @OrderColumn(name = "task_order")
    @Column(name = "task", nullable = false, length = 200)
    private List<String> includedTasks = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "service_excluded_tasks", joinColumns = @JoinColumn(name = "service_id"))
    @OrderColumn(name = "task_order")
    @Column(name = "task", nullable = false, length = 200)
    private List<String> excludedTasks = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "service_requirements", joinColumns = @JoinColumn(name = "service_id"))
    @OrderColumn(name = "requirement_order")
    @Column(name = "requirement", nullable = false, length = 200)
    private List<String> requirements = new ArrayList<>();
    @Column(name = "warranty_eligible", nullable = false)
    private boolean warrantyEligible;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ServiceOffering() {}

    /** Constructs a new service from its required business fields. */
    public ServiceOffering(String categorySlug, String name, String slug, String description,
                           PricingMethod pricingMethod, BigDecimal startingPrice,
                           Integer estimatedMinutes, List<String> includedTasks, List<String> excludedTasks,
                           List<String> requirements, boolean warrantyEligible, boolean active) {
        this.categorySlug = requireText(categorySlug, "Service category is required.").toLowerCase(Locale.ROOT);
        this.name = requireText(name, "Service name is required.");
        this.slug = requireText(slug, "Service slug is required.").toLowerCase(Locale.ROOT);
        this.description = requireText(description, "Service description is required.");
        this.pricingMethod = Objects.requireNonNull(pricingMethod, "Pricing method is required.");
        validatePricing(pricingMethod, startingPrice, estimatedMinutes);
        this.startingPrice = startingPrice;
        this.estimatedMinutes = estimatedMinutes;
        replaceItems(this.includedTasks, includedTasks, "Included tasks");
        replaceItems(this.excludedTasks, excludedTasks, "Excluded tasks");
        replaceItems(this.requirements, requirements, "Requirements");
        this.warrantyEligible = warrantyEligible;
        this.active = active;
    }

    /** Full state constructor for controlled reconstitution and mapping. */
    public ServiceOffering(UUID id, String categorySlug, String name, String slug, String description,
                           PricingMethod pricingMethod, BigDecimal startingPrice, Integer estimatedMinutes,
                           List<String> includedTasks, List<String> excludedTasks, List<String> requirements,
                           boolean warrantyEligible, boolean active, Instant createdAt, Instant updatedAt) {
        this(categorySlug, name, slug, description, pricingMethod, startingPrice, estimatedMinutes,
                includedTasks, excludedTasks, requirements, warrantyEligible, active);
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void updateDetails(String categorySlug, String name, String slug, String description,
                              PricingMethod pricingMethod, BigDecimal startingPrice, Integer estimatedMinutes,
                              List<String> includedTasks, List<String> excludedTasks, List<String> requirements,
                              boolean warrantyEligible) {
        String validCategory = requireText(categorySlug, "Service category is required.").toLowerCase(Locale.ROOT);
        String validName = requireText(name, "Service name is required.");
        String validSlug = requireText(slug, "Service slug is required.").toLowerCase(Locale.ROOT);
        String validDescription = requireText(description, "Service description is required.");
        PricingMethod validMethod = Objects.requireNonNull(pricingMethod, "Pricing method is required.");
        validatePricing(validMethod, startingPrice, estimatedMinutes);
        this.categorySlug = validCategory;
        this.name = validName;
        this.slug = validSlug;
        this.description = validDescription;
        this.pricingMethod = validMethod;
        this.startingPrice = startingPrice;
        this.estimatedMinutes = estimatedMinutes;
        replaceItems(this.includedTasks, includedTasks, "Included tasks");
        replaceItems(this.excludedTasks, excludedTasks, "Excluded tasks");
        replaceItems(this.requirements, requirements, "Requirements");
        this.warrantyEligible = warrantyEligible;
    }

    public void setActive(boolean active) { this.active = active; }

    public void updateDescription(String description) {
        String validDescription = requireText(description, "Service description is required.");
        if (validDescription.length() > 2000) throw new IllegalArgumentException("Service description must be 2000 characters or fewer.");
        this.description = validDescription;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }

    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }

    private static List<String> normalizeItems(List<String> items, String label) {
        if (items == null) return new ArrayList<>();
        if (items.size() > 25) throw new IllegalArgumentException(label + " cannot contain more than 25 items.");
        List<String> normalized = new ArrayList<>(items.size());
        for (String item : items) {
            String value = requireText(item, label + " cannot contain blank items.");
            if (value.length() > 200) throw new IllegalArgumentException(label + " must be 200 characters or fewer per item.");
            normalized.add(value);
        }
        return normalized;
    }

    private static void replaceItems(List<String> target, List<String> items, String label) {
        target.clear();
        target.addAll(normalizeItems(items, label));
    }

    private static void validatePricing(PricingMethod method, BigDecimal price, Integer minutes) {
        if (price != null && price.signum() < 0) throw new IllegalArgumentException("Starting price cannot be negative.");
        if (minutes != null && minutes <= 0) throw new IllegalArgumentException("Estimated duration must be positive.");
        boolean acceptsPrice = method == PricingMethod.FIXED_PRICE || method == PricingMethod.STARTING_FROM;
        if (acceptsPrice && price != null && price.signum() <= 0)
            throw new IllegalArgumentException("A configured starting price must be greater than zero.");
        if (!acceptsPrice && price != null)
            throw new IllegalArgumentException("Quotation and inspection services must not set a starting price.");
    }

    public UUID getId() { return id; }
    public String getCategorySlug() { return categorySlug; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public PricingMethod getPricingMethod() { return pricingMethod; }
    public BigDecimal getStartingPrice() { return startingPrice; }
    public Integer getEstimatedMinutes() { return estimatedMinutes; }
    public List<String> getIncludedTasks() { return List.copyOf(includedTasks); }
    public List<String> getExcludedTasks() { return List.copyOf(excludedTasks); }
    public List<String> getRequirements() { return List.copyOf(requirements); }
    public boolean isWarrantyEligible() { return warrantyEligible; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
