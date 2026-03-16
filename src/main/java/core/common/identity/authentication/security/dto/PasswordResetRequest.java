package core.common.identity.authentication.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PasswordResetRequest {
    @Email
    @NotEmpty
    private String email;

    @NotEmpty
    private String newPassword;
}
