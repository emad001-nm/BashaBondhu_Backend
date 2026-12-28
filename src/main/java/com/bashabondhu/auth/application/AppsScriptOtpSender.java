package com.bashabondhu.auth.application;

import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

@Component
public class AppsScriptOtpSender {
    private final RestClient restClient;
    @Value("${app.otp.apps-script-url:}") private String url;
    @Value("${app.otp.apps-script-secret:}") private String secret;

    public AppsScriptOtpSender(
            @Value("${app.otp.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${app.otp.read-timeout-ms:8000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(Math.max(1000, connectTimeoutMs)));
        factory.setReadTimeout(Duration.ofMillis(Math.max(2000, readTimeoutMs)));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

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
