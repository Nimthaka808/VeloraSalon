package com.velora.booking.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.velora.booking.entity.Appointment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Sends booking emails via Brevo's transactional HTTPS API (port 443).
 * Uses HTTPS instead of SMTP because some hosts block outbound SMTP ports.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");
    private static final URI BREVO_API = URI.create("https://api.brevo.com/v3/smtp/email");

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final boolean enabled;
    private final String apiKey;
    private final String from;
    private final String fromName;

    public EmailService(
            ObjectMapper objectMapper,
            @Value("${app.mail.enabled:true}") boolean enabled,
            @Value("${app.mail.api-key:}") String apiKey,
            @Value("${app.mail.from:no-reply@velora.local}") String from,
            @Value("${app.mail.from-name:Velora Salon}") String fromName
    ) {
        if (enabled && (apiKey == null || apiKey.isBlank())) {
            throw new IllegalStateException(
                    "MAIL_ENABLED=true requires MAIL_API_KEY (Brevo API key). "
                            + "Set it, or set MAIL_ENABLED=false to disable confirmation emails."
            );
        }
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.apiKey = apiKey;
        this.from = from;
        this.fromName = fromName;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public void sendBookingConfirmation(Appointment appointment) {
        send(
                appointment.getEmail(),
                appointment.getCustomerName(),
                "Booking confirmed - " + appointment.getReferenceCode(),
                """
                Hi %s,

                Your appointment at %s is booked.

                Reference: %s
                Service: %s
                Professional: %s
                Date: %s
                Time: %s

                Keep your reference code to view or cancel your booking.
                This is a concept demo booking, not a real salon appointment.

                %s
                """.formatted(
                        appointment.getCustomerName(),
                        fromName,
                        appointment.getReferenceCode(),
                        appointment.getServiceName(),
                        appointment.getStaff().getName(),
                        appointment.getAppointmentDate().format(DATE),
                        appointment.getStartTime().format(TIME) + " - " + appointment.getEndTime().format(TIME),
                        fromName
                )
        );
    }

    public void sendBookingCancelled(Appointment appointment) {
        send(
                appointment.getEmail(),
                appointment.getCustomerName(),
                "Booking cancelled - " + appointment.getReferenceCode(),
                """
                Hi %s,

                Your appointment at %s has been cancelled.

                Reference: %s
                Service: %s
                Date: %s
                Time: %s

                You can book a new time any time through the booking page.

                %s
                """.formatted(
                        appointment.getCustomerName(),
                        fromName,
                        appointment.getReferenceCode(),
                        appointment.getServiceName(),
                        appointment.getAppointmentDate().format(DATE),
                        appointment.getStartTime().format(TIME),
                        fromName
                )
        );
    }

    private void send(String to, String toName, String subject, String text) {
        if (!enabled) {
            log.info("Email disabled; skipping '{}' to {}", subject, to);
            return;
        }
        if (to == null || to.isBlank()) {
            return;
        }
        try {
            Map<String, Object> payload = Map.of(
                    "sender", Map.of("name", fromName, "email", from),
                    "to", List.of(Map.of("email", to.trim(), "name", toName == null ? "" : toName.trim())),
                    "subject", subject,
                    "textContent", text
            );

            HttpRequest request = HttpRequest.newBuilder(BREVO_API)
                    .timeout(Duration.ofSeconds(10))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("Sent '{}' to {} (status {})", subject, to, response.statusCode());
            } else {
                log.warn("Could not send '{}' to {}: HTTP {} {}", subject, to, response.statusCode(), response.body());
            }
        } catch (Exception e) {
            // Do not fail the booking if email delivery fails.
            log.warn("Could not send '{}' to {}: {}", subject, to, e.getMessage());
        }
    }
}
