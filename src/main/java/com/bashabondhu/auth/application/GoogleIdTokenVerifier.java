package com.bashabondhu.auth.application;

import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** Verifies Google ID tokens through Google's tokeninfo endpoint before any account lookup. */
@Component
public class GoogleIdTokenVerifier {
    public record VerifiedGoogleUser(String email, String fullName, String pictureUrl) {}

    private final RestClient restClient = RestClient.create();
    @Value("${app.google.client-id:}") private String clientId;

    public String verifiedEmail(String idToken) {
        return verifiedUser(idToken).email();
    }

    public VerifiedGoogleUser verifiedUser(String idToken) {
        if (clientId == null || clientId.isBlank()) {
            throw new ConflictException("Google sign-in is not configured.");
        }
        try {
            Map<?, ?> claims = restClient.get()
                    .uri(uri -> uri.scheme("https").host("oauth2.googleapis.com").path("/tokeninfo")
                            .queryParam("id_token", idToken).build())
                    .retrieve().body(Map.class);
            if (claims == null
                    || !clientId.equals(claims.get("aud"))
                    || !("accounts.google.com".equals(claims.get("iss"))
                         || "https://accounts.google.com".equals(claims.get("iss")))
                    || !"true".equals(String.valueOf(claims.get("email_verified")))
                    || !(claims.get("email") instanceof String email)
                    || email.isBlank()) {
                throw new IllegalArgumentException("Invalid Google ID token claims");
            }
            String fullName = claims.get("name") instanceof String name && !name.isBlank() ? name.trim() : null;
            String pictureUrl = claims.get("picture") instanceof String pic && pic.startsWith("https://") ? pic.trim() : null;
            return new VerifiedGoogleUser(email.trim(), fullName, pictureUrl);
        } catch (RestClientException | IllegalArgumentException exception) {
            throw new org.springframework.security.authentication.BadCredentialsException("Google sign-in could not be verified.");
        }
    }
}
