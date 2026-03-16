package core.common.identity.authentication.service;

import core.common.identity.authentication.model.OtpPurpose;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Implementation of EmailService for sending real emails via SMTP
 *
 * @author Duc
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Override
    public void sendOtpEmail(String to, String otpCode, OtpPurpose purpose) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(getOtpEmailSubject(purpose));
            message.setText(getOtpEmailBody(otpCode, purpose));
            message.setFrom("thahiostream@gmail.com"); // From address
            
            mailSender.send(message);
            
            log.info("=== REAL EMAIL SENT SUCCESSFULLY ===");
            log.info("To: {}", to);
            log.info("Subject: {}", getOtpEmailSubject(purpose));
            log.info("OTP Code: {}", otpCode);
            log.info("===================================");
            
        } catch (Exception e) {
            log.error("Failed to send OTP email to {}: {}", to, e.getMessage());
        
            log.info("=== FALLBACK MOCK EMAIL ===");
            log.info("To: {}", to);
            log.info("Subject: {}", getOtpEmailSubject(purpose));
            log.info("OTP Code: {}", otpCode);
            log.info("Body: {}", getOtpEmailBody(otpCode, purpose));
            log.info("==========================");
        }
    }

    @Override
    public void sendWelcomeEmail(String to, String displayName) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject("Welcome to Money Care!");
            message.setText(getWelcomeEmailBody(displayName));
            message.setFrom("thahiostream@gmail.com");
            
            mailSender.send(message);
            
            log.info("=== REAL WELCOME EMAIL SENT ===");
            log.info("To: {} ({})", displayName, to);
            log.info("==============================");
            
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", to, e.getMessage());
            
            log.info("=== FALLBACK MOCK WELCOME EMAIL ===");
            log.info("To: {} ({})", displayName, to);
            log.info("==================================");
        }
    }

    private String getOtpEmailSubject(OtpPurpose purpose) {
        return switch (purpose) {
            case SIGNUP -> "Verify your email - Money Care Registration";
            case PASSWORD_RESET -> "Reset your password - Money Care";
            case EMAIL_VERIFICATION -> "Verify your email - Money Care";
            default -> "Verification code - Money Care";
        };
    }

    private String getOtpEmailBody(String otpCode, OtpPurpose purpose) {
        String action = switch (purpose) {
            case SIGNUP -> "complete your registration"; 
            case PASSWORD_RESET -> "reset your password";
            case EMAIL_VERIFICATION -> "verify your email";
            default -> "verify your identity";
        };

        return String.format(
            "Your verification code to %s is: %s\n\n" +
            "This code will expire in 5 minutes.\n" +
            "If you didn't request this code, please ignore this email.\n\n" +
            "Best regards,\n" +
            "Money Care Team",
            action, otpCode
        );
    }

    private String getWelcomeEmailBody(String displayName) {
        return String.format(
            "Dear %s,\n\n" +
            "Welcome to Money Care! Your account has been successfully created.\n\n" +
            "You can now start managing your finances with our powerful tools.\n\n" +
            "If you have any questions, please don't hesitate to contact our support team.\n\n" +
            "Best regards,\n" +
            "Money Care Team",
            displayName
        );
    }
}