// src/main/java/.../listener/UserRegisteredListener.java
package core.common.identity.authentication.security.listener;

import core.common.identity.authentication.client.feign.UserManagementClient;
import core.common.identity.authentication.security.event.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegisteredListener {

    private final UserManagementClient userManagementClient;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRegistered(UserRegisteredEvent e) {
        try {
            userManagementClient.seedDefaults(e.userId(), e.locale(), e.version());
            log.info("Seed defaults OK for user {}", e.userId());
        } catch (Exception ex) {
            log.error("Seed defaults FAILED for user {}: {}", e.userId(), ex.getMessage(), ex);
        }
    }
}
