package com.bashabondhu.settings.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "platform_settings")
public class PlatformSettings {
    @Id @Column(length = 32) private String id;
    @Column(name = "platform_name", nullable = false, length = 120) private String platformName;
    @Column(name = "logo_url", length = 1000) private String logoUrl;
    @Column(name = "homepage_hero_image_url", length = 1000) private String homepageHeroImageUrl;
    @Column(name = "contact_email", length = 254) private String contactEmail;
    @Column(name = "support_phone", length = 30) private String supportPhone;
    @Column(name = "default_language", nullable = false, length = 12) private String defaultLanguage;
    @Column(name = "default_currency", nullable = false, length = 3) private String defaultCurrency;
    @Column(nullable = false, length = 64) private String timezone;
    @Column(name = "cancellation_policy", nullable = false, columnDefinition = "TEXT") private String cancellationPolicy;
    @Column(name = "provider_verification_policy", nullable = false, columnDefinition = "TEXT") private String providerVerificationPolicy;
    @Column(name = "maintenance_mode", nullable = false) private boolean maintenanceMode;
    @Column(name = "privacy_policy", nullable = false, columnDefinition = "TEXT") private String privacyPolicy;
    @Column(name = "terms_and_conditions", nullable = false, columnDefinition = "TEXT") private String termsAndConditions;
    @Column(name = "updated_by") private UUID updatedBy;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private long version;

    protected PlatformSettings() {}

    public static PlatformSettings defaults() {
        PlatformSettings settings = new PlatformSettings();
        settings.id = "platform";
        settings.platformName = "BashaBondhu";
        settings.defaultLanguage = "bn-BD";
        settings.defaultCurrency = "BDT";
        settings.timezone = "Asia/Dhaka";
        settings.cancellationPolicy = "";
        settings.providerVerificationPolicy = "";
        settings.privacyPolicy = "";
        settings.termsAndConditions = "";
        settings.maintenanceMode = false;
        settings.updatedAt = Instant.now();
        return settings;
    }

    public void update(String platformName, String logoUrl, String contactEmail, String supportPhone,
                       String defaultLanguage, String defaultCurrency, String timezone,
                       String cancellationPolicy, String providerVerificationPolicy,
                       boolean maintenanceMode, String privacyPolicy, String termsAndConditions, UUID actor) {
        this.platformName = platformName.trim();
        this.logoUrl = clean(logoUrl);
        this.contactEmail = clean(contactEmail);
        this.supportPhone = clean(supportPhone);
        this.defaultLanguage = defaultLanguage.trim();
        this.defaultCurrency = defaultCurrency.trim().toUpperCase(java.util.Locale.ROOT);
        this.timezone = timezone.trim();
        this.cancellationPolicy = cleanText(cancellationPolicy);
        this.providerVerificationPolicy = cleanText(providerVerificationPolicy);
        this.maintenanceMode = maintenanceMode;
        this.privacyPolicy = cleanText(privacyPolicy);
        this.termsAndConditions = cleanText(termsAndConditions);
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }

    public void updateHomepageHeroImage(String imageUrl, UUID actor) {
        this.homepageHeroImageUrl = clean(imageUrl);
        this.updatedBy = actor;
        this.updatedAt = Instant.now();
    }

    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String cleanText(String value) { return value == null ? "" : value.trim(); }
    public String getId() { return id; }
    public String getPlatformName() { return platformName; }
    public String getLogoUrl() { return logoUrl; }
    public String getHomepageHeroImageUrl() { return homepageHeroImageUrl; }
    public String getContactEmail() { return contactEmail; }
    public String getSupportPhone() { return supportPhone; }
    public String getDefaultLanguage() { return defaultLanguage; }
    public String getDefaultCurrency() { return defaultCurrency; }
    public String getTimezone() { return timezone; }
    public String getCancellationPolicy() { return cancellationPolicy; }
    public String getProviderVerificationPolicy() { return providerVerificationPolicy; }
    public boolean isMaintenanceMode() { return maintenanceMode; }
    public String getPrivacyPolicy() { return privacyPolicy; }
    public String getTermsAndConditions() { return termsAndConditions; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
