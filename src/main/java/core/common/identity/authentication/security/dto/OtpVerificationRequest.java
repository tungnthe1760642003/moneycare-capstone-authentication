package core.common.identity.authentication.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Request DTO for OTP verification during registration
 *
 * @author Duc
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class OtpVerificationRequest {

    @Email(message = "{registration_email_is_not_valid}")
    @NotEmpty(message = "{registration_email_not_empty}")
    private String email;

    @NotEmpty(message = "{otp_code_not_empty}")
    @Size(min = 6, max = 6, message = "{otp_code_invalid_length}")
    private String otpCode;

    private String purpose = "signup";
}