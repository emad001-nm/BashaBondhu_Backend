package com.bashabondhu.auth.application;

import com.bashabondhu.common.exception.ConflictException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Component
public class AppsScriptOtpSender {
    private static final Logger log = LoggerFactory.getLogger(AppsScriptOtpSender.class);
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Duration readTimeout;
    @Value("${app.otp.apps-script-url:}") private String url;
    @Value("${app.otp.apps-script-secret:}") private String secret;

    public AppsScriptOtpSender(
            ObjectMapper objectMapper,
            @Value("${app.otp.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${app.otp.read-timeout-ms:12000}") int readTimeoutMs) {
        this.objectMapper = objectMapper;
        this.readTimeout = Duration.ofMillis(Math.max(4000, readTimeoutMs));
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(2000, connectTimeoutMs)))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public void send(String email, String code) {
        if (url.isBlank() || secret.isBlank()) {
            throw new ConflictException("Email recovery is not configured yet.");
        }
        String result = postJson(Map.of(
                "secret", secret.trim(),
                "to", email,
                "subject", "BashaBondhu password recovery code",
                "code", code
        ));
        if (!"ok".equals(result)) {
            throw new ConflictException(switch (result) {
                case "unauthorized" -> "Email relay authorization failed. Check APPS_SCRIPT_OTP_SECRET matches OTP_SHARED_SECRET.";
                case "access_denied" -> "Email relay requires public Web App access ('Anyone'). Update your Apps Script deployment.";
                default -> "The recovery email could not be sent. Please try again later.";
            });
        }
    }

    public boolean sendMail(String email, String subject, String body) {
        if (url.isBlank() || secret.isBlank()) {
            log.warn("Transactional email skipped: APPS_SCRIPT_OTP_URL or APPS_SCRIPT_OTP_SECRET is blank.");
            return false;
        }
        return "ok".equals(postJson(Map.of(
                "secret", secret.trim(),
                "to", email,
                "subject", subject,
                "body", body
        )));
    }

    /**
     * Google Apps Script Web Apps respond to POST /exec with HTTP 302 redirecting to
     * script.googleusercontent.com/macros/echo?... which MUST be fetched via GET.
     * Standard HttpURLConnection fails or drops JSON bodies on this hop.
     */
    private String postJson(Map<String, String> payload) {
        try {
            String endpoint = url.trim();
            String jsonBody = objectMapper.writeValueAsString(payload);
            HttpRequest post = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(readTimeout)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(post, HttpResponse.BodyHandlers.ofString());
            int hops = 0;
            while (isRedirect(response.statusCode()) && hops < 4) {
                String location = response.headers().firstValue("Location").orElse("");
                if (location.isBlank()) break;
                URI nextUri = URI.create(endpoint).resolve(location);
                if (nextUri.getHost() != null && nextUri.getHost().contains("accounts.google.com")) {
                    log.warn("Apps Script Web App redirected to Google login. Set 'Who has access' to 'Anyone' in Deploy -> Manage deployments.");
                    return "access_denied";
                }
                HttpRequest get = HttpRequest.newBuilder(nextUri)
                        .timeout(readTimeout)
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                response = httpClient.send(get, HttpResponse.BodyHandlers.ofString());
                hops++;
            }

            String body = response.body() == null ? "" : response.body().trim();
            if (body.startsWith("<")) {
                log.warn("Apps Script returned HTML (HTTP {}) instead of JSON. Ensure deployment URL ends with /exec and access is 'Anyone'.", response.statusCode());
                return "access_denied";
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Apps Script HTTP error {}: {}", response.statusCode(), body.length() > 200 ? body.substring(0, 200) : body);
                return "http_error";
            }
            Map<?, ?> parsed = objectMapper.readValue(body, Map.class);
            if (Boolean.TRUE.equals(parsed.get("ok"))) {
                return "ok";
            }
            String err = parsed.get("error") == null ? "unknown" : String.valueOf(parsed.get("error"));
            log.warn("Apps Script mail relay rejected request with error='{}'", err);
            return err;
        } catch (Exception exception) {
            log.warn("Failed to call Apps Script mail relay: {} - {}", exception.getClass().getSimpleName(), exception.getMessage());
            return "send_failed";
        }
    }

    private static boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }
}
