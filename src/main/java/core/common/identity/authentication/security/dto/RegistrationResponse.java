package core.common.identity.authentication.security.dto;

import lombok.AllArgsConstructor;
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
@AllArgsConstructor
public class RegistrationResponse {

	private String message;
	private boolean otpSent;
	private String codeHint; // e.g., "1xx4x6"
	private String expiresAt; // ISO format

	public RegistrationResponse(String message) {
		this.message = message;
		this.otpSent = false;
	}
}
