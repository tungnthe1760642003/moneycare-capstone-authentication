package core.common.identity.authentication.security.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Response DTO for OTP verification
 *
 * @author Duc
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OtpVerificationResponse {

    private boolean verified;
    private String message;
    private String accessToken;
    private String refreshToken;

    public OtpVerificationResponse(boolean verified, String message) {
        this.verified = verified;
        this.message = message;
    }
}