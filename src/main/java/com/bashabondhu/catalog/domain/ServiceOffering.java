package com.bashabondhu.catalog.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Document(collection = "services")
@CompoundIndexes({
        @CompoundIndex(name = "ix_services_category_active", def = "{'category_slug': 1, 'active': 1}"),
        @CompoundIndex(name = "ix_services_active_name", def = "{'active': 1, 'name': 1}")
})
public class ServiceOffering {
    @Id
    private UUID id;
    @Field("category_slug")
    private String categorySlug;
    private String name;
    @Indexed(unique = true)
    private String slug;
    private String description;
    @Field("pricing_method")
    private PricingMethod pricingMethod;
    @Field("starting_price")
    private BigDecimal startingPrice;
    @Field("estimated_minutes")
    private Integer estimatedMinutes;
    @Field("included_tasks")
    private List<String> includedTasks = new ArrayList<>();
    @Field("excluded_tasks")
    private List<String> excludedTasks = new ArrayList<>();
    private List<String> requirements = new ArrayList<>();
    @Field("warranty_eligible")
    private boolean warrantyEligible;
    private boolean active;
    @Field("created_at")
    private Instant createdAt;
    @Field("updated_at")
    private Instant updatedAt;

    protected ServiceOffering() {}

    /** Constructs a new service from its required business fields. */
    public ServiceOffering(String categorySlug, String name, String slug, String description,
                           PricingMethod pricingMethod, BigDecimal startingPrice,
                           Integer estimatedMinutes, List<String> includedTasks, List<String> excludedTasks,
                           List<String> requirements, boolean warrantyEligible, boolean active) {
        this.id = UUID.randomUUID();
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
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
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
        this.updatedAt = Instant.now();
    }

    public void setActive(boolean active) {
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public void updateDescription(String description) {
        String validDescription = requireText(description, "Service description is required.");
        if (validDescription.length() > 2000) throw new IllegalArgumentException("Service description must be 2000 characters or fewer.");
        this.description = validDescription;
        this.updatedAt = Instant.now();
    }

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
