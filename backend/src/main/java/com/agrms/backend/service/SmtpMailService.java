package com.agrms.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Production Gmail SMTP mail adapter using environment-configured credentials (MAIL_USERNAME / MAIL_APP_PASSWORD).
 */
@Service
@ConditionalOnProperty(name = "app.mail.mode", havingValue = "smtp")
public class SmtpMailService implements MailService {

    private static final Logger log = LoggerFactory.getLogger(SmtpMailService.class);

    private final JavaMailSender mailSender;
    private final String mailUsername;
    private final String mailPassword;
    private final String fromAddress;
    private final String frontendPublicUrl;

    public SmtpMailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword,
            @Value("${app.mail.from:}") String fromAddress,
            @Value("${app.frontend.public-url:http://localhost:5173}") String frontendPublicUrl) {
        this.mailSender = mailSender;
        this.mailUsername = mailUsername;
        this.mailPassword = mailPassword;
        this.fromAddress = fromAddress;
        this.frontendPublicUrl = frontendPublicUrl;
    }

    @Override
    public void sendPasswordResetInstructions(String recipientEmail, String resetToken) {
        if (mailUsername == null || mailUsername.isBlank()
                || mailPassword == null || mailPassword.isBlank()) {
            throw new IllegalStateException(
                    "SMTP mail mode is enabled, but MAIL_USERNAME or MAIL_APP_PASSWORD is missing.");
        }

        String sender = (fromAddress != null && !fromAddress.isBlank()) ? fromAddress.trim() : mailUsername.trim();
        String baseUrl = frontendPublicUrl != null ? frontendPublicUrl.replaceAll("/+$", "") : "http://localhost:5173";
        String resetUrl = baseUrl + "/reset-password?token=" + resetToken;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(recipientEmail);
        message.setSubject("AgriSmart — Password Reset Request (Valid 15 Minutes)");
        message.setText(
                "Hello,\n\n"
                        + "A password reset was requested for your Agriculture Management System (AgriSmart) account.\n\n"
                        + "Reset Link:\n"
                        + resetUrl
                        + "\n\n"
                        + "Or paste this reset token on the Reset Password page:\n"
                        + resetToken
                        + "\n\n"
                        + "This token expires in 15 minutes. If you did not request this reset, you can safely ignore this email.\n");

        try {
            mailSender.send(message);
            log.info("Dispatched password reset email via SMTP to '{}'.", recipientEmail);
        } catch (MailException ex) {
            log.error("Failed to send password reset email via SMTP to '{}': {}", recipientEmail, ex.getMessage());
            throw new IllegalStateException("Unable to send password reset email right now. Please verify SMTP configuration.", ex);
        }
    }
}
