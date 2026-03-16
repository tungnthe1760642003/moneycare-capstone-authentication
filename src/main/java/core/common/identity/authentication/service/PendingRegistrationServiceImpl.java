package core.common.identity.authentication.service;

import core.common.identity.authentication.security.dto.RegistrationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Service
@Slf4j
public class PendingRegistrationServiceImpl implements PendingRegistrationService {

    private final Map<String, RegistrationRequest> pendingRegistrations = new ConcurrentHashMap<>();

    @Override
    public void storeRegistrationData(String email, RegistrationRequest registrationRequest) {
        pendingRegistrations.put(email.toLowerCase(), registrationRequest);
        log.debug("Stored registration data for email: {}", email);
    }

    @Override
    public RegistrationRequest getRegistrationData(String email) {
        return pendingRegistrations.get(email.toLowerCase());
    }

    @Override
    public void removeRegistrationData(String email) {
        RegistrationRequest removed = pendingRegistrations.remove(email.toLowerCase());
        if (removed != null) {
            log.debug("Removed registration data for email: {}", email);
        }
    }

    @Override
    public boolean hasRegistrationData(String email) {
        return pendingRegistrations.containsKey(email.toLowerCase());
    }
}