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
public class RefreshTokenResponse {

    private String token;          // new access token
    private String refreshToken;   // new refresh token (optional)
    private Long tokenExpires;     // expiration timestamp
}
