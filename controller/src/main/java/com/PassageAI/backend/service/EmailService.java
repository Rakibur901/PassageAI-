package com.PassageAI.backend.service;

import com.PassageAI.backend.exception.ApiException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Zero-cost transactional email sender.
 *
 * <p>Supports free HTTP email APIs so the backend works on hosts that block SMTP:
 * <ul>
 *   <li><b>Brevo</b> ({@code EMAIL_PROVIDER=brevo}, 300 free emails/day, works with a verified personal email)</li>
 *   <li><b>Resend</b> ({@code EMAIL_PROVIDER=resend}, 100 free emails/day)</li>
 * </ul>
 * When {@code EMAIL_API_KEY} is blank (local development), emails are logged instead
 * of failing so password reset can still be tested locally.</p>
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final String provider;
    private final String apiKey;
    private final String fromEmail;
    private final String fromName;
    private final RestClient restClient;

    @Autowired
    public EmailService(
            @Value("${app.email.provider:brevo}") String provider,
            @Value("${app.email.api-key:}") String apiKey,
            @Value("${app.email.from-email:noreply@passageai.app}") String fromEmail,
            @Value("${app.email.from-name:Passage AI}") String fromName) {
        this.provider = provider == null ? "brevo" : provider.trim().toLowerCase(Locale.ROOT);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.fromEmail = fromEmail == null || fromEmail.isBlank()
                ? "noreply@passageai.app"
                : fromEmail.trim();
        this.fromName = fromName == null || fromName.isBlank()
                ? "Passage AI"
                : fromName.trim();

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    /** Sends a password reset email with a single-use link. */
    public void sendPasswordReset(String recipientEmail, String resetUrl, int expiryMinutes) {
        String subject = "Reset your Passage AI password";
        String textBody = "We received a request to reset your Passage AI password.\n\n"
                + "Open this link within " + expiryMinutes + " minutes to choose a new password:\n"
                + resetUrl + "\n\n"
                + "If you did not request this, you can safely ignore this email.";
        String htmlBody = "<div style=\"font-family:system-ui,-apple-system,sans-serif;max-width:520px;margin:0 auto;color:#1f2937;\">"
                + "<h2 style=\"margin-bottom:12px;\">Reset your password</h2>"
                + "<p>We received a request to reset the password for your Passage AI account.</p>"
                + "<p style=\"margin:24px 0;\">"
                + "<a href=\"" + escapeHtml(resetUrl) + "\" "
                + "style=\"display:inline-block;background:#4f46e5;color:#ffffff;text-decoration:none;padding:12px 20px;border-radius:8px;font-weight:600;\">"
                + "Reset password</a></p>"
                + "<p style=\"font-size:14px;color:#4b5563;\">This link expires in " + expiryMinutes
                + " minutes and can only be used once. If you did not request a reset, you can ignore this email.</p>"
                + "</div>";

        send(recipientEmail, subject, textBody, htmlBody);
    }

    /** Sends a weekly deadline digest email (upcoming tasks & closing scholarships). */
    public void sendDeadlineDigest(String recipientEmail, String subject,
                                   String textBody, String htmlBody) {
        send(recipientEmail, subject, textBody, htmlBody);
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    private void send(String to, String subject, String textContent, String htmlContent) {
        if (apiKey.isBlank()) {
            log.info("[DEV EMAIL FALLBACK] To: {} | Subject: {}\n{}", to, subject, textContent);
            return;
        }

        try {
            if ("resend".equals(provider)) {
                sendViaResend(to, subject, textContent, htmlContent);
            } else {
                sendViaBrevo(to, subject, textContent, htmlContent);
            }
        } catch (RestClientException exception) {
            log.error("Failed to send email via provider '{}': {}", provider, exception.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Unable to send email right now. Please try again later.");
        }
    }

    private void sendViaBrevo(String to, String subject, String textContent, String htmlContent) {
        Map<String, Object> body = Map.of(
                "sender", Map.of("name", fromName, "email", fromEmail),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "textContent", textContent,
                "htmlContent", htmlContent);

        restClient.post()
                .uri("https://api.brevo.com/v3/smtp/email")
                .header("api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private void sendViaResend(String to, String subject, String textContent, String htmlContent) {
        String fromHeader = fromName + " <" + fromEmail + ">";
        Map<String, Object> body = Map.of(
                "from", fromHeader,
                "to", List.of(to),
                "subject", subject,
                "text", textContent,
                "html", htmlContent);

        restClient.post()
                .uri("https://api.resend.com/emails")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
