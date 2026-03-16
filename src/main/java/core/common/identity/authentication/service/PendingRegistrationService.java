package core.common.identity.authentication.service;

import core.common.identity.authentication.security.dto.RegistrationRequest;

/**
 * Service for managing pending registrations
 *
 * @author Duc
 */
public interface PendingRegistrationService {

    void storeRegistrationData(String email, RegistrationRequest registrationRequest);

    RegistrationRequest getRegistrationData(String email);

    void removeRegistrationData(String email);

    boolean hasRegistrationData(String email);
}