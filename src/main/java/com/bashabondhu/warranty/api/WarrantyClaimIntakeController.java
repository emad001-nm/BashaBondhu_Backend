package com.bashabondhu.warranty.api;

import com.bashabondhu.warranty.api.WarrantyDtos.*;import com.bashabondhu.warranty.application.WarrantyManagementService;import jakarta.validation.Valid;import java.util.UUID;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
@Validated @RestController @RequestMapping("/api/v1/warranty/claims") @PreAuthorize("hasRole('CUSTOMER')")
public class WarrantyClaimIntakeController{
 private final WarrantyManagementService warranty;public WarrantyClaimIntakeController(WarrantyManagementService warranty){this.warranty=warranty;}
 @PostMapping public Claim submit(@AuthenticationPrincipal UUID actor,@Valid@RequestBody ClaimRequest request,jakarta.servlet.http.HttpServletRequest http){return warranty.openClaim(actor,request,http.getRemoteAddr());}
}
