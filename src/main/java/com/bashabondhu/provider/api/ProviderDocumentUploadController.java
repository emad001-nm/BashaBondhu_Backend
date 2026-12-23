package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.ProviderVerificationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/providers/verification/documents")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderDocumentUploadController {
    private final ProviderVerificationService verification;
    public ProviderDocumentUploadController(ProviderVerificationService verification) { this.verification = verification; }

    @PostMapping("/upload-url")
    public ProviderVerificationService.UploadUrl uploadUrl(@AuthenticationPrincipal UUID providerId,
            @Valid @RequestBody VerificationUploadRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return verification.initiateUpload(providerId, request, httpRequest.getRemoteAddr());
    }
}
