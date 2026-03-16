package core.common.identity.authentication.security.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Response DTO cho OTP errors với code để FE xử lý
 */
@Getter
@AllArgsConstructor
public class OtpErrorResponse {
    private int status;
    private String code;      // OTP_NOT_FOUND, OTP_EXPIRED, OTP_INVALID, OTP_MAX_ATTEMPTS
    private String message;   // Message tiếng Việt cho user
}
