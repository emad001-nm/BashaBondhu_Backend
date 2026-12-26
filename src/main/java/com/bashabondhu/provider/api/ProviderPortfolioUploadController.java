package com.bashabondhu.provider.api;

import com.bashabondhu.provider.application.PrivateS3VerificationStorage;
import com.bashabondhu.provider.application.PublicProviderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.UUID;

@RestController
public class ProviderPortfolioUploadController {
    private final PrivateS3VerificationStorage storage;
    private final PublicProviderService providers;

    public ProviderPortfolioUploadController(PrivateS3VerificationStorage storage, PublicProviderService providers) {
        this.storage = storage;
        this.providers = providers;
    }

    @PostMapping("/api/v1/provider/portfolio/upload-url")
    @PreAuthorize("hasRole('PROVIDER')")
    public UploadUrl uploadUrl(@AuthenticationPrincipal UUID providerId, @Valid @RequestBody UploadRequest request) {
        if (!request.contentType().equals("image/jpeg") && !request.contentType().equals("image/png")
                && !request.contentType().equals("image/webp"))
            throw new IllegalArgumentException("Portfolio images must be JPG, PNG or WebP.");
        if (request.sizeBytes() > 10L * 1024 * 1024)
            throw new IllegalArgumentException("Portfolio images must be 10 MB or smaller.");
        String extension = request.contentType().equals("image/jpeg") ? "jpg"
                : request.contentType().equals("image/png") ? "png" : "webp";
        String key = "provider-portfolio/" + providerId + "/" + UUID.randomUUID() + "." + extension;
        return new UploadUrl("s3:" + key, storage.uploadUrl(key, request.contentType()));
    }

    @GetMapping("/api/v1/providers/{providerId}/portfolio/{itemId}/image")
    public ResponseEntity<byte[]> publicImage(@PathVariable UUID providerId, @PathVariable UUID itemId) {
        String key = providers.publicPortfolioImageKey(providerId, itemId);
        MediaType type = key.toLowerCase(Locale.ROOT).endsWith(".png") ? MediaType.IMAGE_PNG
                : key.toLowerCase(Locale.ROOT).endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "public, max-age=300")
                .contentType(type).body(storage.download(key));
    }

    public record UploadRequest(@NotBlank @Size(max = 120) String filename,
                                @NotBlank String contentType,
                                @Min(1) @Max(10485760) long sizeBytes) {}
    public record UploadUrl(String imageUrl, String uploadUrl) {}
}
