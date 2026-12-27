package com.velora.booking.service;

import com.velora.booking.entity.Appointment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;
    private final String fromName;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.enabled:true}") boolean enabled,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password,
            @Value("${app.mail.from:no-reply@velora.local}") String from,
            @Value("${app.mail.from-name:Velora Salon}") String fromName
    ) {
        if (enabled && (username.isBlank() || password.isBlank())) {
            throw new IllegalStateException(
                    "MAIL_ENABLED=true requires MAIL_USERNAME and MAIL_PASSWORD (Brevo SMTP key). "
                            + "Set them, or set MAIL_ENABLED=false to disable confirmation emails."
            );
        }
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
        this.fromName = fromName;
    }

    public void sendBookingConfirmation(Appointment appointment) {
        send(
                appointment.getEmail(),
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

    private void send(String to, String subject, String text) {
        if (!enabled) {
            log.info("Email disabled; skipping '{}' to {}", subject, to);
            return;
        }
        if (to == null || to.isBlank()) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to.trim());
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("Sent '{}' to {}", subject, to);
        } catch (Exception e) {
            // Do not fail the booking if email delivery fails.
            log.warn("Could not send '{}' to {}: {}", subject, to, e.getMessage());
        }
    }
}
