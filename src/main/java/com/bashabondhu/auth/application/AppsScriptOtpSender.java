package com.bashabondhu.auth.application;

import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class AppsScriptOtpSender {
    private final RestClient restClient = RestClient.create();
    @Value("${app.otp.apps-script-url:}") private String url;
    @Value("${app.otp.apps-script-secret:}") private String secret;

    public void send(String email, String code) {
        if (url.isBlank() || secret.isBlank()) throw new ConflictException("Email recovery is not configured yet.");
        try {
            restClient.post().uri(url).body(Map.of(
                    "secret", secret,
                    "to", email,
                    "subject", "BashaBondhu password recovery code",
                    "code", code
            )).retrieve().toBodilessEntity();
        } catch (Exception exception) {
            throw new ConflictException("The recovery email could not be sent. Please try again later.");
        }
    }
}
