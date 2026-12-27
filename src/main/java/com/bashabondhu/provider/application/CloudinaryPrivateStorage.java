package com.bashabondhu.provider.application;

import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.TreeMap;

/** Signed direct uploads and server-only delivery for private Cloudinary assets. */
@Component
public class CloudinaryPrivateStorage {
    @Value("${app.cloudinary.cloud-name:}") private String cloudName;
    @Value("${app.cloudinary.api-key:}") private String apiKey;
    @Value("${app.cloudinary.api-secret:}") private String apiSecret;

    public String uploadUrl(String publicId, String contentType) {
        requireConfigured();
        long timestamp = Instant.now().getEpochSecond();
        TreeMap<String, String> params = new TreeMap<>();
        params.put("public_id", publicId);
        params.put("timestamp", Long.toString(timestamp));
        params.put("type", "authenticated");
        String signature = sha1(paramsAsString(params) + apiSecret);
        return "https://api.cloudinary.com/v1_1/" + enc(cloudName) + "/raw/upload?public_id=" + enc(publicId)
                + "&timestamp=" + timestamp + "&type=authenticated&api_key=" + enc(apiKey)
                + "&signature=" + signature;
    }

    public String keyWithExtension(String key, String contentType) {
        if (key.matches(".*\\.[A-Za-z0-9]{2,5}$")) return key;
        String extension = switch (contentType.toLowerCase(java.util.Locale.ROOT)) {
            case "application/pdf" -> "pdf";
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> throw new ConflictException("This file type is not supported for Cloudinary storage.");
        };
        return key + "." + extension;
    }

    public byte[] download(String publicId) {
        requireConfigured();
        try {
            // The signed authenticated delivery URL is generated and consumed only by the API.
            com.cloudinary.Cloudinary cloudinary = new com.cloudinary.Cloudinary("cloudinary://" + apiKey + ":" + apiSecret + "@" + cloudName);
            String url = cloudinary.url().secure(true).resourceType("raw").type("authenticated")
                    .signed(true).generate(publicId);
            try (var input = URI.create(url).toURL().openStream()) {
                return input.readAllBytes();
            }
        } catch (Exception exception) {
            throw new ConflictException("The private file could not be retrieved from Cloudinary.");
        }
    }

    private void requireConfigured() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank())
            throw new ConflictException("Cloudinary storage is not configured. Set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY and CLOUDINARY_API_SECRET.");
    }

    private static String paramsAsString(TreeMap<String, String> params) {
        return params.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static String sha1(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-1 is not available.", exception);
        }
    }

    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
}
