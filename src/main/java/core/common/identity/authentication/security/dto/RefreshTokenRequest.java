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
public class RefreshTokenRequest {

    @NotEmpty(message = "{refresh_token_not_empty}")
    private String refreshToken;
}
