package com.bashabondhu.warranty.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Document(collection = "warranty_policies")
@CompoundIndex(name = "ix_warranty_policy_active_date", def = "{'active': 1, 'effective_from': 1}")
public class WarrantyPolicy {
    @Id private UUID id;
    @Field("service_id") @Indexed(name = "uk_warranty_policy_service", unique = true) private UUID serviceId;
    @Field("duration_days") private int durationDays;
    private String terms;
    @Field("effective_from") private LocalDate effectiveFrom;
    private boolean active;
    @Field("created_by") private UUID createdBy;
    @Field("created_at") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected WarrantyPolicy() {}

    public WarrantyPolicy(UUID serviceId, int durationDays, String terms, LocalDate effectiveFrom, boolean active, UUID actor) {
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
        update(durationDays, terms, effectiveFrom, active);
        this.serviceId = serviceId;
        this.createdBy = actor;
    }

    public void update(int days, String terms, LocalDate from, boolean active) {
        if (days < 1 || days > 3650)
            throw new IllegalArgumentException("Warranty duration must be between 1 and 3650 days.");
        if (terms == null || terms.isBlank() || terms.length() > 3000)
            throw new IllegalArgumentException("Warranty terms are required and must be 3000 characters or fewer.");
        if (from == null)
            throw new IllegalArgumentException("Warranty effective date is required.");
        this.durationDays = days;
        this.terms = terms.trim();
        this.effectiveFrom = from;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getServiceId() { return serviceId; }
    public int getDurationDays() { return durationDays; }
    public String getTerms() { return terms; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public boolean isActive() { return active; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
