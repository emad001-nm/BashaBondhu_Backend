package com.bashabondhu.settings.api;

import com.bashabondhu.settings.api.SystemSettingsDtos.View;
import com.bashabondhu.settings.application.HomepageHeroImageStorage;
import com.bashabondhu.settings.application.SystemSettingsService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/api/v1/admin/system-settings")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SYSTEM_SETTINGS_MANAGE')")
public class SystemSettingsController {
    private final SystemSettingsService service;
    private final HomepageHeroImageStorage imageStorage;

    public SystemSettingsController(SystemSettingsService service, HomepageHeroImageStorage imageStorage) {
        this.service = service;
        this.imageStorage = imageStorage;
    }

    @GetMapping public View get() { return service.get(); }

    @PutMapping
    @CacheEvict(cacheNames = "public-homepage-meta", allEntries = true)
    public View update(@AuthenticationPrincipal UUID actor, @Valid @RequestBody SystemSettingsDtos.UpdateRequest request,
                       jakarta.servlet.http.HttpServletRequest http) {
        return service.update(actor, request, http.getRemoteAddr());
    }

    @PostMapping(value = "/homepage-image", consumes = "multipart/form-data")
    @CacheEvict(cacheNames = "public-homepage-meta", allEntries = true)
    public View uploadHomepageImage(@AuthenticationPrincipal UUID actor, @RequestPart("file") MultipartFile file,
                                    jakarta.servlet.http.HttpServletRequest http) {
        String url = imageStorage.upload(file);
        return service.updateHomepageHeroImage(actor, url, http.getRemoteAddr());
    }

    @DeleteMapping("/homepage-image")
    @CacheEvict(cacheNames = "public-homepage-meta", allEntries = true)
    public View removeHomepageImage(@AuthenticationPrincipal UUID actor, jakarta.servlet.http.HttpServletRequest http) {
        return service.updateHomepageHeroImage(actor, null, http.getRemoteAddr());
    }
}
