package core.common.identity.authentication.security.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;


/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Data
public class LoginRequest {

	@NotEmpty(message = "{login_email_not_empty}")
	private String email;

	@NotEmpty(message = "{login_password_not_empty}")
	private String password;


}
