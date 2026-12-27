package com.bashabondhu.settings.api;
import com.bashabondhu.settings.api.SystemSettingsDtos.*;import com.bashabondhu.settings.application.SystemSettingsService;import jakarta.validation.Valid;import java.util.UUID;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
@Validated @RestController @RequestMapping("/api/v1/admin/system-settings") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SYSTEM_SETTINGS_MANAGE')")
public class SystemSettingsController{private final SystemSettingsService service;public SystemSettingsController(SystemSettingsService service){this.service=service;}
 @GetMapping public View get(){return service.get();}
 @PutMapping @CacheEvict(cacheNames="public-homepage-meta") public View update(@AuthenticationPrincipal UUID actor,@Valid@RequestBody UpdateRequest request,jakarta.servlet.http.HttpServletRequest http){return service.update(actor,request,http.getRemoteAddr());}
}
