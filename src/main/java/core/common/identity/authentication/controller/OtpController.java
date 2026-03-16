package core.common.identity.authentication.controller;

import core.common.identity.authentication.exceptions.OtpException;
import core.common.identity.authentication.security.dto.*;
import core.common.identity.authentication.security.service.UserService;
import core.common.identity.authentication.service.OtpService;
import core.common.identity.authentication.model.OtpPurpose;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;

/**
 * Controller for OTP verification operations
 *
 * @author Duc
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/otp")
@Slf4j
public class OtpController {

    private final UserService userService;
    private final OtpService otpService;

    @PostMapping("/verify-registration")
    @Operation(tags = "OTP Service", description = "Verify OTP code to complete user registration")
    public ResponseEntity<OtpVerificationResponse> verifyRegistrationOtp(
            @Valid @RequestBody OtpVerificationRequest request) {
        // Normalize email to lowercase
        String email = request.getEmail().toLowerCase().trim();
        
        try {
            OtpVerificationResponse response = userService.verifyRegistrationOtp(
                email, 
                request.getOtpCode()
            );
            
            if (response.isVerified()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("Error verifying OTP: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new OtpVerificationResponse(false, "Lỗi xác thực OTP. Vui lòng thử lại."));
        }
    }

    @PostMapping("/resend")
    @Operation(tags = "OTP Service", description = "Resend OTP code")
    public ResponseEntity<OtpSendResponse> resendOtp(@Valid @RequestBody OtpResendRequest request) {
        // Normalize email to lowercase
        String email = request.getEmail().toLowerCase().trim();
        
        try {
            var otpRequest = otpService.resendOtp(
                email, 
                OtpPurpose.fromValue(request.getPurpose())
            );
            
            OtpSendResponse response = new OtpSendResponse(
                true,
                "OTP mới đã được gửi đến email của bạn",
                otpRequest.getCodeHint(),
                otpRequest.getExpiresAt().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            );
            
            return ResponseEntity.ok(response);
            
        } catch (OtpException e) {
            // Rate limit hoặc cooldown
            log.warn("OTP rate limit/cooldown: {}", e.getMessage());
            return ResponseEntity.badRequest()
                .body(new OtpSendResponse(false, e.getMessage(), null, null));
        } catch (Exception e) {
            log.error("Error resending OTP: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                .body(new OtpSendResponse(false, e.getMessage(), null, null));
        }
    }

    @GetMapping("/status/{email}")
    @Operation(tags = "OTP Service", description = "Check if there's a pending OTP for an email")
    public ResponseEntity<Boolean> checkOtpStatus(@PathVariable String email) {
        // Normalize email to lowercase
        String normalizedEmail = email.toLowerCase().trim();
        
        try {
            boolean hasPending = otpService.hasPendingOtp(normalizedEmail, OtpPurpose.SIGNUP);
            return ResponseEntity.ok(hasPending);
            
        } catch (Exception e) {
            log.error("Error checking OTP status: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(false);
        }
    }
}