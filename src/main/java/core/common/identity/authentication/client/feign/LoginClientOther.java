package core.common.identity.authentication.client.feign;

import core.common.identity.authentication.model.User;
import core.common.identity.authentication.security.dto.LoginRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "user-service", url = "http://localhost:9999")
public interface LoginClientOther {

    @PostMapping("/login")
    String login(@RequestBody LoginRequest request);
}
