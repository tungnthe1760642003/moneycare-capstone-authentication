package core.common.identity.authentication.controller;

import core.common.identity.authentication.exceptions.OtpException;
import core.common.identity.authentication.security.dto.ForgotPasswordRequest;
import core.common.identity.authentication.security.dto.OtpVerificationRequest;
import core.common.identity.authentication.security.dto.PasswordResetRequest;
import core.common.identity.authentication.security.dto.OtpVerificationResponse;
import core.common.identity.authentication.security.dto.OtpResendRequest;
import core.common.identity.authentication.security.dto.OtpSendResponse;
import core.common.identity.authentication.security.dto.GenericResponse;
import core.common.identity.authentication.security.service.UserService;
import core.common.identity.authentication.service.OtpService;
import core.common.identity.authentication.service.PendingResetService;
import core.common.identity.authentication.utils.GeneralMessageAccessor;
import core.common.identity.authentication.model.OtpPurpose;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
@RestController
@RequestMapping("/forgot-password")
@RequiredArgsConstructor
@Slf4j
public class ForgotPasswordController {

    private final UserService userService;
    private final OtpService otpService;
    private final PendingResetService pendingResetService;
    private final GeneralMessageAccessor messages;

    // Helper: chặn reset nếu tài khoản không có mật khẩu cục bộ
    private void ensurePasswordResetAllowed(String email) {
        // sẽ throw nếu user không tồn tại
        userService.findByEmail(email);

        boolean hasLocalPwd = userService.hasLocalPassword(email);
        if (!hasLocalPwd) {
            throw new IllegalStateException("Tài khoản này đăng nhập bằng Google, Zalo và không có mật khẩu cục bộ để đặt lại. Vui lòng đăng nhập bằng phương thức xã hội tương ứng.");
        }
    }

    @PostMapping("/request")
    public ResponseEntity<GenericResponse> requestForgotPassword(@RequestBody ForgotPasswordRequest request) {
        // Normalize email to lowercase
        var email = request.getEmail().toLowerCase().trim();

        try {
            ensurePasswordResetAllowed(email);

            // Generate OTP
            otpService.generateAndSendOtp(email, "email", "EMAIL", OtpPurpose.PASSWORD_RESET);
            pendingResetService.storeResetData(email, true);

            return ResponseEntity.ok(
                    new GenericResponse(messages.getMessage(null, "otp_sent_successfully"))
            );

        } catch (IllegalStateException ex) {
            log.warn("⚠️ Forgot-password request failed for {}: {}", email, ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new GenericResponse(ex.getMessage()));
        } catch (OtpException ex) {
            // Rate limit hoặc cooldown
            log.warn("OTP rate limit for {}: {}", email, ex.getMessage());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new GenericResponse(ex.getMessage()));
        } catch (Exception ex) {
            log.error("Forgot-password internal error for {}: {}", email, ex.getMessage(), ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new GenericResponse("Không thể gửi mã xác thực. Vui lòng thử lại sau."));
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<OtpVerificationResponse> verifyForgotPasswordOtp(
            @RequestBody OtpVerificationRequest request) {
        // Normalize email to lowercase
        String email = request.getEmail().toLowerCase().trim();

        try {
            ensurePasswordResetAllowed(email);

            // Chỉ gọi, nếu sai sẽ ném OtpException
            otpService.verifyOtp(
                    email,
                    OtpPurpose.PASSWORD_RESET,
                    request.getOtpCode()
            );

            // Nếu không ném, tức là OTP hợp lệ
            pendingResetService.markVerified(email);
            return ResponseEntity.ok(new OtpVerificationResponse(true, "Xác thực OTP thành công"));

        } catch (OtpException ex) {
            // Xử lý OTP sai / hết lượt
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new OtpVerificationResponse(false, ex.getMessage()));
        } catch (IllegalStateException ex) {
            // Xử lý các lỗi khác
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new OtpVerificationResponse(false, ex.getMessage()));
        }
    }


    @PostMapping("/resend")
    @Operation(tags = "Forgot Password", description = "Resend OTP code for password reset")
    public ResponseEntity<OtpSendResponse> resendForgotPasswordOtp(@Valid @RequestBody OtpResendRequest request) {
        // Normalize email to lowercase
        String email = request.getEmail().toLowerCase().trim();
        
        try {
            ensurePasswordResetAllowed(email);

            var otpRequest = otpService.resendOtp(
                    email,
                    OtpPurpose.PASSWORD_RESET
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
            log.warn("OTP rate limit/cooldown for password reset {}: {}", email, e.getMessage());
            return ResponseEntity.badRequest()
                    .body(new OtpSendResponse(false, e.getMessage(), null, null));
        } catch (Exception e) {
            log.error("Error resending OTP for password reset: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(new OtpSendResponse(false, e.getMessage(), null, null));
        }
    }

    @PostMapping("/reset")
    public ResponseEntity<GenericResponse> resetPassword(@RequestBody PasswordResetRequest request) {
        // Normalize email to lowercase
        var email = request.getEmail().toLowerCase().trim();
        var newPassword = request.getNewPassword();

        try {
            ensurePasswordResetAllowed(email);

            if (!pendingResetService.isVerified(email)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new GenericResponse("Vui lòng xác thực OTP trước"));
            }

            userService.updatePasswordByEmail(email, newPassword);
            pendingResetService.removeResetData(email);

            return ResponseEntity.ok(new GenericResponse("Đặt lại mật khẩu thành công"));

        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new GenericResponse(ex.getMessage()));
        }
    }
}
