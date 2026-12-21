package com.agrms.backend.service;

public interface MailService {
    void sendPasswordResetInstructions(String recipientEmail, String resetToken);
}
