package com.agrms.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Local development mail adapter that logs password reset links/tokens instead of sending SMTP email.
 */
@Service
@ConditionalOnProperty(name = "app.mail.mode", havingValue = "dev-log", matchIfMissing = true)
public class DevLogMailService implements MailService {

    private static final Logger log = LoggerFactory.getLogger(DevLogMailService.class);
    private final String frontendPublicUrl;

    public DevLogMailService(
            @Value("${app.frontend.public-url:http://localhost:5173}") String frontendPublicUrl) {
        this.frontendPublicUrl = frontendPublicUrl;
    }

    @Override
    public void sendPasswordResetInstructions(String recipientEmail, String resetToken) {
        String baseUrl = frontendPublicUrl != null ? frontendPublicUrl.replaceAll("/+$", "") : "http://localhost:5173";
        log.info(
                "[DEV MAIL MODE] Password reset requested for '{}'. Use reset token '{}' at {}/reset-password?token={} (valid 15 minutes).",
                recipientEmail,
                resetToken,
                baseUrl,
                resetToken);
    }
}
