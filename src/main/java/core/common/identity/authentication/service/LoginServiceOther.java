package core.common.identity.authentication.service;
import core.common.identity.authentication.client.feign.LoginClientOther;
import core.common.identity.authentication.model.User;
import core.common.identity.authentication.security.dto.LoginRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginServiceOther {

    private final LoginClientOther userClient;

    public String login(String username, String password) {
        LoginRequest request = new LoginRequest(username, password);
        return userClient.login(request);
    }
}
