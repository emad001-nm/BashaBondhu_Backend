package com.bashabondhu.warranty.api;

import com.bashabondhu.warranty.api.WarrantyDtos.*;import com.bashabondhu.warranty.application.WarrantyManagementService;import com.bashabondhu.warranty.domain.WarrantyClaimStatus;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.UUID;import org.springframework.data.domain.*;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
@Validated @RestController @RequestMapping("/api/v1/admin/warranty") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_WARRANTY_MANAGE')")
public class WarrantyAdminController{
 private final WarrantyManagementService warranty;public WarrantyAdminController(WarrantyManagementService warranty){this.warranty=warranty;}
 @GetMapping("/summary")public Summary summary(){return warranty.summary();}
 @GetMapping("/policies")public java.util.List<Policy> policies(){return warranty.listPolicies();}
 @PostMapping("/policies")@org.springframework.cache.annotation.CacheEvict(cacheNames={"admin-service-list","public-service-catalog"},allEntries=true)public Policy createPolicy(@AuthenticationPrincipal UUID actor,@Valid@RequestBody PolicyRequest request,jakarta.servlet.http.HttpServletRequest http){return warranty.savePolicy(actor,null,request,http.getRemoteAddr());}
 @PutMapping("/policies/{id}")@org.springframework.cache.annotation.CacheEvict(cacheNames={"admin-service-list","public-service-catalog"},allEntries=true)public Policy updatePolicy(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody PolicyRequest request,jakarta.servlet.http.HttpServletRequest http){return warranty.savePolicy(actor,id,request,http.getRemoteAddr());}
 @GetMapping("/claims")public Page<Claim> claims(@RequestParam(required=false)String query,@RequestParam(required=false)WarrantyClaimStatus status,@RequestParam(defaultValue="0")@Min(0)int page,@RequestParam(defaultValue="20")@Min(1)@Max(100)int size){return warranty.listClaims(query,status,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"))));}
 @GetMapping("/claims/{id}")public Claim claim(@PathVariable UUID id){return warranty.claim(id);}
 @PatchMapping("/claims/{id}/review")public Claim review(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody ReviewStart request,jakarta.servlet.http.HttpServletRequest http){return warranty.reviewClaim(actor,id,request.reason(),http.getRemoteAddr());}
 @PatchMapping("/claims/{id}/decision")public Claim decision(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody ClaimDecision request,jakarta.servlet.http.HttpServletRequest http){return warranty.decide(actor,id,request,http.getRemoteAddr());}
}
