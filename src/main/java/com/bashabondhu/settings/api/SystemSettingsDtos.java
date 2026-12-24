package com.bashabondhu.settings.api;
import jakarta.validation.constraints.*;import java.time.Instant;import java.util.UUID;
public final class SystemSettingsDtos{private SystemSettingsDtos(){}
 public record UpdateRequest(@NotBlank @Size(max=120)String platformName,@Size(max=1000)String logoUrl,@Email @Size(max=254)String contactEmail,@Pattern(regexp="^$|\\+?[0-9][0-9 ()-]{6,28}")String supportPhone,@NotBlank @Pattern(regexp="[a-z]{2}(?:-[A-Z]{2})?")String defaultLanguage,@NotBlank @Pattern(regexp="[A-Z]{3}")String defaultCurrency,@NotBlank @Size(max=64)String timezone,@Size(max=3000)String cancellationPolicy,@Size(max=5000)String providerVerificationPolicy,boolean maintenanceMode,@Size(max=12000)String privacyPolicy,@Size(max=12000)String termsAndConditions,@NotBlank @Size(max=500)String reason){}
 public record View(String platformName,String logoUrl,String contactEmail,String supportPhone,String defaultLanguage,String defaultCurrency,String timezone,String cancellationPolicy,String providerVerificationPolicy,boolean maintenanceMode,String privacyPolicy,String termsAndConditions,UUID updatedBy,Instant updatedAt,boolean gatewayCredentialsManagedOutsideAdmin){}
}
