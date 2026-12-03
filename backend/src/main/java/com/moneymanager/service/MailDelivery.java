package com.moneymanager.service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import jakarta.annotation.PostConstruct;
import jakarta.mail.internet.MimeMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MailDelivery {
    private static final Logger LOG = LoggerFactory.getLogger(MailDelivery.class);
    private final ObjectProvider<JavaMailSender> smtp;
    private final ObjectMapper json;
    private final Environment environment;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    @Value("${app.mail.mode}") private String mode;
    @Value("${app.mail.from}") private String from;
    @Value("${app.mail.api-key:}") private String apiKey;
    @Value("${spring.mail.username:}") private String smtpUser;
    @Value("${spring.mail.password:}") private String smtpPassword;

    public MailDelivery(ObjectProvider<JavaMailSender> smtp, ObjectMapper json, Environment environment) {
        this.smtp = smtp;
        this.json = json;
        this.environment = environment;
    }

    @PostConstruct
    void validate() {
        switch (mode) {
            case "local" -> {
                if (environment.acceptsProfiles(Profiles.of("prod"))) throw new IllegalArgumentException("Production requires an email provider");
            }
            case "smtp" -> {
                if (from.isBlank() || smtpUser.isBlank() || smtpPassword.isBlank()) {
                    throw new IllegalArgumentException("SMTP requires MAIL_FROM, SMTP_USERNAME and SMTP_PASSWORD");
                }
            }
            case "brevo-api" -> {
                if (from.isBlank() || apiKey.isBlank()) {
                    throw new IllegalArgumentException("Brevo API requires MAIL_FROM and BREVO_API_KEY");
                }
            }
            default -> throw new IllegalArgumentException("Unsupported MAIL_MODE");
        }
    }

    public boolean isLocal() { return "local".equals(mode); }

    public void send(String to, String subject, String body, byte[] attachment) {
        if (isLocal()) {
            if (attachment != null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Email delivery is disabled in local mode. Download the spreadsheet instead.");
            return;
        }
        try {
            if ("smtp".equals(mode)) {
                JavaMailSender sender = smtp.getObject();
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, attachment != null, "UTF-8");
                helper.setFrom(from);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(body);
                if (attachment != null) {
                    helper.addAttachment("transactions.xlsx", new org.springframework.core.io.ByteArrayResource(attachment),
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                }
                sender.send(message);
                return;
            }
            Map<String, Object> payload = new LinkedHashMap<>(Map.of(
                "sender", Map.of("email", from), "to", List.of(Map.of("email", to)),
                "subject", subject, "textContent", body));
            if (attachment != null) payload.put("attachment", List.of(Map.of(
                "name", "transactions.xlsx", "content", Base64.getEncoder().encodeToString(attachment))));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(10)).header("api-key", apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) throw new IllegalStateException("Provider returned HTTP " + status);
        } catch (Exception failure) {
            if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
            LOG.warn("Email delivery failed ({})", failure.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Email delivery is temporarily unavailable. Please try again.");
        }
    }
}
