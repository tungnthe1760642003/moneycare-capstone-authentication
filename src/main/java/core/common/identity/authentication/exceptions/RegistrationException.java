package core.common.identity.authentication.exceptions;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Getter
@RequiredArgsConstructor
public class RegistrationException extends RuntimeException {

	private final String errorMessage;

}
