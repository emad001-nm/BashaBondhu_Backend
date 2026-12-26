package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.ProviderVerificationService;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/provider/verification")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderSelfVerificationController {
    private final ProviderVerificationService verification;

    public ProviderSelfVerificationController(ProviderVerificationService verification) {
        this.verification = verification;
    }

    @GetMapping
    public ProviderVerificationService.ProviderVerificationSummary summary(
            @AuthenticationPrincipal UUID providerId, jakarta.servlet.http.HttpServletRequest request) {
        return verification.selfSummary(providerId, request.getRemoteAddr());
    }

    @GetMapping("/documents/{documentId}/preview")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal UUID providerId, @PathVariable UUID documentId,
                                          jakarta.servlet.http.HttpServletRequest request) {
        var document = verification.providerPreview(providerId, documentId, request.getRemoteAddr());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(document.filename()).build().toString())
                .body(document.content());
    }
}
