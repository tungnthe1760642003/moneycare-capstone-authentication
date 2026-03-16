package core.common.identity.authentication.security.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Response DTO for OTP send/resend operations
 *
 * @author Duc
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OtpSendResponse {

    private boolean sent;
    private String message;
    private String codeHint;
    private String expiresAt;
}