package com.bashabondhu.settings.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "platform_settings")
public class PlatformSettings {
    @Id private String id;
    @Field("platform_name") private String platformName;
    @Field("logo_url") private String logoUrl;
    @Field("homepage_hero_image_url") private String homepageHeroImageUrl;
    @Field("contact_email") private String contactEmail;
    @Field("support_phone") private String supportPhone;
    @Field("default_language") private String defaultLanguage;
    @Field("default_currency") private String defaultCurrency;
    private String timezone;
    @Field("cancellation_policy") private String cancellationPolicy;
    @Field("provider_verification_policy") private String providerVerificationPolicy;
    @Field("maintenance_mode") private boolean maintenanceMode;
    @Field("privacy_policy") private String privacyPolicy;
    @Field("terms_and_conditions") private String termsAndConditions;
    @Field("updated_by") private UUID updatedBy;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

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
