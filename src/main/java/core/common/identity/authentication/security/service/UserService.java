package core.common.identity.authentication.security.service;

import core.common.identity.authentication.model.User;
import core.common.identity.authentication.security.dto.AuthenticatedUserDto;
import core.common.identity.authentication.security.dto.RegistrationRequest;
import core.common.identity.authentication.security.dto.RegistrationResponse;
import core.common.identity.authentication.security.dto.OtpVerificationResponse;

import java.util.UUID;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
public interface UserService {

	User findByEmail(String email);

	User findByUsername(String username);

	RegistrationResponse registration(RegistrationRequest registrationRequest);

	OtpVerificationResponse verifyRegistrationOtp(String email, String otpCode);

	AuthenticatedUserDto findAuthenticatedUserByUsername(String username);

	AuthenticatedUserDto findAuthenticatedUserByEmail(String email);

    User createGoogleUser(String email);

    void updatePasswordByEmail(String email, String newPassword);


    boolean hasLocalPassword(String email);

    AuthenticatedUserDto findAuthenticatedUserById(UUID userId);
}
