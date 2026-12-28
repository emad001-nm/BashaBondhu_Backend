package com.bashabondhu.promotion.api;

import com.bashabondhu.promotion.api.PromotionDtos.*;import com.bashabondhu.promotion.application.PromotionManagementService;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.*;import org.springframework.data.domain.*;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
@Validated @RestController @RequestMapping("/api/v1/admin/promotions") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROMOTION_MANAGE')")
public class PromotionAdminController{
 private final PromotionManagementService promotions;public PromotionAdminController(PromotionManagementService promotions){this.promotions=promotions;}
 @GetMapping("/summary")public Summary summary(){return promotions.summary();}
 @GetMapping("/options/services")public List<Option> services(){return promotions.serviceOptions();}
 @GetMapping("/options/locations")public List<Option> locations(){return promotions.locationOptions();}
 @GetMapping public Page<View> list(@RequestParam(required=false)String query,@RequestParam(required=false)String lifecycle,@RequestParam(defaultValue="0")@Min(0)int page,@RequestParam(defaultValue="20")@Min(1)@Max(100)int size){return promotions.list(query,lifecycle,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"))));}
 @PostMapping @CacheEvict(cacheNames="public-homepage-meta", allEntries=true) public View create(@AuthenticationPrincipal UUID actor,@Valid@RequestBody Request request,jakarta.servlet.http.HttpServletRequest http){return promotions.create(actor,request,http.getRemoteAddr());}
 @PutMapping("/{id}") @CacheEvict(cacheNames="public-homepage-meta", allEntries=true) public View update(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody Request request,jakarta.servlet.http.HttpServletRequest http){return promotions.update(actor,id,request,http.getRemoteAddr());}
 @PatchMapping("/{id}/status") @CacheEvict(cacheNames="public-homepage-meta", allEntries=true) public View status(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody ActiveChange request,jakarta.servlet.http.HttpServletRequest http){return promotions.setActive(actor,id,request,http.getRemoteAddr());}
}
