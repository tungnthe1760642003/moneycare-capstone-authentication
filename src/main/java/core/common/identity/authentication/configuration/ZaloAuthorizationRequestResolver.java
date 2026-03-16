package core.common.identity.authentication.configuration;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;

import java.util.LinkedHashMap;
import java.util.Map;

public class ZaloAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {

    private final DefaultOAuth2AuthorizationRequestResolver delegate;

    public ZaloAuthorizationRequestResolver(ClientRegistrationRepository repo, String authorizationRequestBaseUri) {
        this.delegate = new DefaultOAuth2AuthorizationRequestResolver(repo, authorizationRequestBaseUri);
    }

    @Override public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
        return customize(delegate.resolve(request));
    }

    @Override public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
        return customize(delegate.resolve(request, clientRegistrationId));
    }

    private OAuth2AuthorizationRequest customize(OAuth2AuthorizationRequest req) {
        if (req == null) return null;
        String regId = (String) req.getAttributes().get(OAuth2ParameterNames.REGISTRATION_ID);
        if (!"zalo".equalsIgnoreCase(regId)) return req;

        Map<String, Object> add = new LinkedHashMap<>(req.getAdditionalParameters());
        add.put("app_id", req.getClientId());

        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(req.getAuthorizationUri())
                .clientId(req.getClientId())
                .redirectUri(req.getRedirectUri())
                .scopes(req.getScopes())
                .state(req.getState())
                .additionalParameters(add)
                .attributes(req.getAttributes())
                .build();
    }
}
