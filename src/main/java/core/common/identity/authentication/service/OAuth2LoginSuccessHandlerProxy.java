package core.common.identity.authentication.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * ✅ Proxy để tránh circular dependency giữa SecurityConfig <-> JwtTokenService
 */
@Slf4j
@Component
public class OAuth2LoginSuccessHandlerProxy extends SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private WebApplicationContext context;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        // 🔄 Lấy bean thật từ context (runtime mới khởi tạo)
        var realHandler = context.getBean(OAuth2LoginSuccessHandler.class);
        realHandler.onAuthenticationSuccess(request, response, authentication);
    }
}
