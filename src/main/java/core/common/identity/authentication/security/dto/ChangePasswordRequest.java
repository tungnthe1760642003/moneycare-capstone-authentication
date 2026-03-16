package core.common.identity.authentication.security.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordRequest {

    @NotEmpty(message = "{change_password_old_not_empty}")
    private String oldPassword;

    @NotEmpty(message = "{change_password_new_not_empty}")
    private String newPassword;

    @NotEmpty(message = "{change_password_confirm_not_empty}")
    private String confirmPassword;
}
