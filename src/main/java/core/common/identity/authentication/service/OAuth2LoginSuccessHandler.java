package core.common.identity.authentication.service;

import core.common.identity.authentication.configuration.OAuth2RedirectProperties;
import core.common.identity.authentication.model.Provider;
import core.common.identity.authentication.repository.AuthIdentityRepository;
import core.common.identity.authentication.security.jwt.JwtAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtAuthService jwtAuthService;
    private final OAuth2RedirectProperties redirectProperties;
    private final AuthIdentityRepository authIdentityRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User principal = (OAuth2User) authentication.getPrincipal();
        String registrationId = (authentication instanceof OAuth2AuthenticationToken oat)
                ? oat.getAuthorizedClientRegistrationId() : null;

        log.info("OAuth2 attributes: {}", principal.getAttributes());
        String subject = principal.getAttribute("sub");
        String name = principal.getAttribute("name");
        if (subject == null) subject = principal.getAttribute("id");
        log.info("[OAUTH-SUCCESS] User resolved | subject={} provider={}",
                subject, toProviderEnum(registrationId));
        Provider provider = toProviderEnum(registrationId);
        UUID userId = authIdentityRepository
                .findUserIdByProviderAndProviderSubject(provider, subject)
                .orElseThrow(() -> new IllegalStateException("AuthIdentity not found post-login"));
        log.info("[OAUTH-SUCCESS] User resolved | userId={} provider={}",
                userId, toProviderEnum(registrationId));

        // Set JWT cookie HttpOnly + Secure + SameSite=None + Domain
        jwtAuthService.setCookieForUserId(userId, name, response);
        log.debug("[OAUTH-SUCCESS] JWT cookie set for userId={}", userId);


        String locale = extractLocaleFromRequest(request);
        String redirectUrl = redirectProperties.buildRedirectUrl(locale, redirectProperties.getSuccessPath());
        response.sendRedirect(redirectUrl);
    }

    private String extractLocaleFromRequest(HttpServletRequest request) {
        var s = request.getSession(false);
        if (s != null && s.getAttribute("locale") != null) {
            String loc = s.getAttribute("locale").toString();
            if ("vi".equals(loc) || "en".equals(loc)) return loc;
        }
        String referer = request.getHeader("Referer");
        if (referer != null) {
            if (referer.contains("/vi/")) return "vi";
            if (referer.contains("/en/")) return "en";
        }
        return "vi";

    }

    private Provider toProviderEnum(String registrationId) {
        for (Provider p : Provider.values())
            if (p.name().equalsIgnoreCase(registrationId)) return p;
        throw new IllegalArgumentException("Unsupported provider: " + registrationId);
    }
}
