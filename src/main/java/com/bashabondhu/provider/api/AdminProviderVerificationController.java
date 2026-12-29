package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.ProviderVerificationService;
import com.bashabondhu.provider.application.ProviderManagementService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/provider-verification")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROVIDER_VERIFY')")
public class AdminProviderVerificationController {
    private final ProviderVerificationService verification;
    private final ProviderManagementService providers;
    public AdminProviderVerificationController(ProviderVerificationService verification, ProviderManagementService providers) {
        this.verification = verification;
        this.providers = providers;
    }

    @PatchMapping("/{providerId}/decision")
    @CacheEvict(cacheNames = {"admin-overview", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    public ProviderAccountView decide(@AuthenticationPrincipal UUID actorId, @PathVariable UUID providerId,
            @Valid @RequestBody ProviderVerificationDecisionRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return providers.decideVerification(actorId, providerId, request, httpRequest.getRemoteAddr());
    }

    @GetMapping("/{providerId}/documents")
    public java.util.List<VerificationDocumentView> documents(@AuthenticationPrincipal UUID actorId, @PathVariable UUID providerId,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return verification.adminDocuments(actorId, providerId, httpRequest.getRemoteAddr());
    }

    @PostMapping("/{providerId}/request-documents")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestDocuments(@AuthenticationPrincipal UUID actorId, @PathVariable UUID providerId,
            @Valid @RequestBody RequestAdditionalDocuments request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        verification.requestAdditionalDocuments(actorId, providerId, request.reason(), httpRequest.getRemoteAddr());
    }

    @GetMapping("/documents/{documentId}/preview")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal UUID actorId, @PathVariable UUID documentId,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        var document = verification.preview(actorId, documentId, httpRequest.getRemoteAddr());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(document.filename()).build().toString())
                .body(document.content());
    }
}
