package com.bashabondhu.provider.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "provider_service_capabilities")
@CompoundIndexes({
        @CompoundIndex(name = "uk_provider_service_capability", def = "{'provider_id': 1, 'service_id': 1}", unique = true),
        @CompoundIndex(name = "ix_psc_service_status_enabled", def = "{'service_id': 1, 'status': 1, 'enabled': 1, 'provider_id': 1}"),
        @CompoundIndex(name = "ix_psc_provider_status_enabled", def = "{'provider_id': 1, 'status': 1, 'enabled': 1}")
})
public class ProviderServiceCapability {
    @Id
    private UUID id;
    @Field("provider_id") private UUID providerId;
    @Field("service_id") private UUID serviceId;
    @Field("experience_years") private int experienceYears;
    @Field("proposed_price") private BigDecimal proposedPrice;
    private boolean enabled;
    private ProviderCapabilityStatus status;
    @Field("decision_reason") private String decisionReason;
    @Field("updated_at") private Instant updatedAt;

    protected ProviderServiceCapability() {}

    public ProviderServiceCapability(UUID providerId, UUID serviceId, int experienceYears, BigDecimal proposedPrice, boolean enabled) {
        this.id = UUID.randomUUID();
        this.providerId = providerId;
        this.serviceId = serviceId;
        this.experienceYears = experienceYears;
        this.proposedPrice = proposedPrice;
        this.enabled = enabled;
        this.status = ProviderCapabilityStatus.PENDING;
        this.updatedAt = Instant.now();
    }

    public void submit(int experienceYears, BigDecimal proposedPrice, boolean enabled) {
        this.experienceYears = experienceYears;
        this.proposedPrice = proposedPrice;
        this.enabled = enabled;
        this.status = ProviderCapabilityStatus.PENDING;
        this.decisionReason = null;
        this.updatedAt = Instant.now();
    }

    public void decide(ProviderCapabilityStatus status, String reason) {
        this.status = status;
        this.decisionReason = reason;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; }
    public int getExperienceYears() { return experienceYears; }
    public BigDecimal getProposedPrice() { return proposedPrice; }
    public boolean isEnabled() { return enabled; }
    public ProviderCapabilityStatus getStatus() { return status; }
    public String getDecisionReason() { return decisionReason; }
    public Instant getUpdatedAt() { return updatedAt; }
}
