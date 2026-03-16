package core.common.identity.authentication.service;

import core.common.identity.authentication.client.feign.UserManagementClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
@Slf4j
@Service
@RequiredArgsConstructor
public class SeedDefaultsPostService {

    private final UserManagementClient userManagementClient;
    
    public void postSeedDefaults(
            String userId,
            String locale,
            Integer version
            //,String bearerToken
    ) {
        try {
            var resp = userManagementClient.seedDefaults(
                    userId,
                    (locale != null ? locale : "vi-VN"),
                    version

                   // ,bearerToken
            );
            log.info("[seed-defaults] userId={} result={}", userId, resp);
        } catch (Exception ex) {
            log.error("[seed-defaults] failed for userId={}: {}", userId, ex.getMessage(), ex);
        }
    }
}
