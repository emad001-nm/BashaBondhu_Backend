package com.bashabondhu.provider.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "provider_service_capabilities", uniqueConstraints =
        @UniqueConstraint(name = "uk_provider_service_capability", columnNames = {"provider_id", "service_id"}))
public class ProviderServiceCapability {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "provider_id", nullable = false) private UUID providerId;
    @Column(name = "service_id", nullable = false) private UUID serviceId;
    @Column(name = "experience_years", nullable = false) private int experienceYears;
    @Column(name = "proposed_price", precision = 12, scale = 2) private BigDecimal proposedPrice;
    @Column(nullable = false) private boolean enabled;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private ProviderCapabilityStatus status;
    @Column(name = "decision_reason", length = 500) private String decisionReason;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected ProviderServiceCapability() {}
    public ProviderServiceCapability(UUID providerId, UUID serviceId, int experienceYears, BigDecimal proposedPrice, boolean enabled) {
        this.providerId = providerId; this.serviceId = serviceId; this.experienceYears = experienceYears;
        this.proposedPrice = proposedPrice; this.enabled = enabled; this.status = ProviderCapabilityStatus.PENDING;
    }
    public void submit(int experienceYears, BigDecimal proposedPrice, boolean enabled) {
        this.experienceYears = experienceYears; this.proposedPrice = proposedPrice; this.enabled = enabled;
        this.status = ProviderCapabilityStatus.PENDING; this.decisionReason = null;
    }
    public void decide(ProviderCapabilityStatus status, String reason) { this.status = status; this.decisionReason = reason; }
    @PrePersist @PreUpdate void touch() { updatedAt = Instant.now(); }
    public UUID getId() { return id; } public UUID getProviderId() { return providerId; }
    public UUID getServiceId() { return serviceId; } public int getExperienceYears() { return experienceYears; }
    public BigDecimal getProposedPrice() { return proposedPrice; } public boolean isEnabled() { return enabled; }
    public ProviderCapabilityStatus getStatus() { return status; } public String getDecisionReason() { return decisionReason; }
    public Instant getUpdatedAt() { return updatedAt; }
}
