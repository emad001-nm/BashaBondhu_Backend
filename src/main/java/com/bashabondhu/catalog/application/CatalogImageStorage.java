package com.bashabondhu.catalog.application;

import com.bashabondhu.common.exception.ConflictException;
import com.cloudinary.Cloudinary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class CatalogImageStorage {
    @Value("${app.cloudinary.cloud-name:}") private String cloudName;
    @Value("${app.cloudinary.api-key:}") private String apiKey;
    @Value("${app.cloudinary.api-secret:}") private String apiSecret;

    private volatile Cloudinary client;

    private Cloudinary cloudinary() {
        Cloudinary existing = client;
        if (existing != null) return existing;
        synchronized (this) {
            if (client == null) {
                Map<String, Object> config = new HashMap<>();
                config.put("cloud_name", cloudName);
                config.put("api_key", apiKey);
                config.put("api_secret", apiSecret);
                client = new Cloudinary(config);
            }
            return client;
        }
    }

    public String upload(byte[] bytes, String contentType, String extension) {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank())
            throw new ConflictException("Category image storage is not configured. Set the Cloudinary credentials.");
        try {
            Map<String, Object> options = new HashMap<>();
            options.put("folder", "bashabondhu/service-categories");
            options.put("public_id", UUID.randomUUID().toString());
            options.put("resource_type", "image");
            options.put("type", "upload");
            options.put("overwrite", false);
            Object result = cloudinary().uploader().upload(bytes, options).get("secure_url");
            if (!(result instanceof String url) || url.isBlank()) throw new IllegalStateException("Cloudinary returned no image URL.");
            // Cloudinary applies this transformation at its CDN edge and keeps
            // the stored original unchanged for future layouts/devices.
            return url.replace("/image/upload/", "/image/upload/f_auto,q_auto,w_1200,c_limit/");
        } catch (Exception exception) {
            throw new ConflictException("Category image could not be stored in Cloudinary.");
        }
    }
}
