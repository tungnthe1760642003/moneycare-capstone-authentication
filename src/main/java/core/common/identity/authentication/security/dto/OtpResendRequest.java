package core.common.identity.authentication.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Request DTO for OTP resend
 *
 * @author Duc
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class OtpResendRequest {

    @Email(message = "{registration_email_is_not_valid}")
    @NotEmpty(message = "{registration_email_not_empty}")
    private String email;

    private String purpose = "signup";
}