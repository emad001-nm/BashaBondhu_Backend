package com.bashabondhu.settings.application;

import com.bashabondhu.common.exception.ConflictException;
import com.cloudinary.Cloudinary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Component
public class HomepageHeroImageStorage {
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    @Value("${app.cloudinary.cloud-name:}") private String cloudName;
    @Value("${app.cloudinary.api-key:}") private String apiKey;
    @Value("${app.cloudinary.api-secret:}") private String apiSecret;

    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new ConflictException("Choose a homepage image to upload.");
        if (file.getSize() > MAX_IMAGE_BYTES) throw new ConflictException("Homepage images must be 5 MB or smaller.");
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(java.util.Locale.ROOT);
        if (!contentType.equals("image/jpeg") && !contentType.equals("image/png") && !contentType.equals("image/webp"))
            throw new ConflictException("Homepage image must be a JPG, PNG or WebP file.");
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank())
            throw new ConflictException("Cloudinary storage is not configured.");
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("cloud_name", cloudName);
            config.put("api_key", apiKey);
            config.put("api_secret", apiSecret);
            Map<String, Object> options = new HashMap<>();
            options.put("folder", "bashabondhu/homepage");
            options.put("public_id", "hero");
            options.put("resource_type", "image");
            options.put("type", "upload");
            options.put("overwrite", true);
            options.put("invalidate", true);
            Object result = new Cloudinary(config).uploader().upload(file.getBytes(), options).get("secure_url");
            if (!(result instanceof String url) || url.isBlank()) throw new IllegalStateException("Cloudinary returned no image URL.");
            return url.replace("/image/upload/", "/image/upload/f_auto,q_auto,w_1800,c_limit/");
        } catch (ConflictException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ConflictException("Homepage image could not be stored in Cloudinary.");
        }
    }
}
