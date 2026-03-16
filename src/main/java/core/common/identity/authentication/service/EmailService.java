package core.common.identity.authentication.service;

import core.common.identity.authentication.model.OtpPurpose;

/**
 * Service interface for sending emails
 *
 * @author Duc
 */
public interface EmailService {

    /**
     * Send OTP code via email
     * 
     * @param to recipient email address
     * @param otpCode the OTP code to send
     * @param purpose purpose of the OTP (signup, login, etc.)
     */
    void sendOtpEmail(String to, String otpCode, OtpPurpose purpose);

    /**
     * Send welcome email after successful registration
     * 
     * @param to recipient email address
     * @param displayName user's display name
     */
    void sendWelcomeEmail(String to, String displayName);
}