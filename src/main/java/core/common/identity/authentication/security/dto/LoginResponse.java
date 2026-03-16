package core.common.identity.authentication.security.dto;

import core.common.identity.authentication.model.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Getter
@Setter
@AllArgsConstructor
public class LoginResponse {

	private String token;
	private String refreshToken;
	private Long tokenExpires;
	private UserDTO user;
    private UUID userId;

}