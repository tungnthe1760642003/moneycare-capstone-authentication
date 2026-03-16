package core.common.identity.authentication.service;

import core.common.identity.authentication.exceptions.RegistrationException;
import core.common.identity.authentication.repository.UserRepository;
import core.common.identity.authentication.security.dto.RegistrationRequest;
import core.common.identity.authentication.utils.ProjectConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserValidationService {

	private static final String EMAIL_ALREADY_EXISTS = "email_already_exists";

	private static final String USERNAME_ALREADY_EXISTS = "username_already_exists";

	private final UserRepository userRepository;

	private final MessageSourceService messageSourceService;

	public void validateUser(RegistrationRequest registrationRequest) {

		final String email = registrationRequest.getEmail();
		final String username = registrationRequest.getUsername();
		checkEmail(email);
		//checkTenant(tenant);
		checkUsername(username);
	}


	private void checkUsername(String username) {

		final boolean existsByUsername = userRepository.existsByUsername(username);

		if (existsByUsername) {

			log.warn("{} is already being used!", username);

			final String existsUsername = messageSourceService.get(USERNAME_ALREADY_EXISTS, null, ProjectConstants.VN_LOCALE);
			throw new RegistrationException(existsUsername);
		}

	}

	private void checkEmail(String email) {
		final boolean existsByEmail = userRepository.existsByEmail(email);
		if (existsByEmail) {

			log.warn("{} is already being used!", email);

			final String existsEmail = messageSourceService.get(EMAIL_ALREADY_EXISTS, null, ProjectConstants.VN_LOCALE);
			throw new RegistrationException(existsEmail);
		}
	}

}
