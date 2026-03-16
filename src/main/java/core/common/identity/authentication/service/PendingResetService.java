package core.common.identity.authentication.service;

import org.springframework.stereotype.Service;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PendingResetService {

    private final ConcurrentHashMap<String, Boolean> resetMap = new ConcurrentHashMap<>();

    public void storeResetData(String email, boolean verified) {
        resetMap.put(email, verified);
    }

    public boolean isVerified(String email) {
        return resetMap.getOrDefault(email, false);
    }

    public void markVerified(String email) {
        resetMap.put(email, true);
    }

    public void removeResetData(String email) {
        resetMap.remove(email);
    }
}
