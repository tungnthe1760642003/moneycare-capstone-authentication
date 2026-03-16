package core.common.identity.authentication.client.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "user-management", url = "${user.management.url}")
public interface UserManagementClient {

    @PostMapping("/internal/users/{userId}/seed-defaults")
    Map<String, Object> seedDefaults(
            @PathVariable("userId") String userId,
            @RequestParam("locale") String locale,
            @RequestParam(value = "version", required = false) Integer version
         //   ,@RequestHeader("Authorization") String authorization
    );
}
