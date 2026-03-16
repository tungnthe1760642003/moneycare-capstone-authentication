package core.common.identity.authentication.configuration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.*;
import org.springframework.security.oauth2.client.endpoint.DefaultAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Objects;

@Configuration
public class OAuth2ClientsConfig {

    @Bean
    public OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> zaloTokenClient() {
        return request -> {
            var reg = request.getClientRegistration();
            if (!"zalo".equalsIgnoreCase(reg.getRegistrationId())) {
                return new DefaultAuthorizationCodeTokenResponseClient().getTokenResponse(request);
            }

            var ex = request.getAuthorizationExchange();
            String code = ex.getAuthorizationResponse().getCode();
            String redirectUri = ex.getAuthorizationRequest().getRedirectUri();

            System.out.println(">>> Zalo redirectUri sent: " + redirectUri);
            System.out.println(">>> Token URL: " + reg.getProviderDetails().getTokenUri());
            System.out.println(">>> App ID: " + reg.getClientId());

            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("app_id", reg.getClientId());
            form.add("code", code);
            form.add("redirect_uri", redirectUri);
            form.add("grant_type", "authorization_code");
            form.add("app_secret", reg.getClientSecret());
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set(HttpHeaders.ACCEPT, "*/*");
            headers.set("secret_key", reg.getClientSecret());

            RestTemplate rest = new RestTemplate();
            ResponseEntity<String> res = rest.postForEntity(
                    reg.getProviderDetails().getTokenUri(),
                    new HttpEntity<>(form, headers),
                    String.class
            );

            if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("invalid_token_response",
                                "Zalo token exchange failed: " + res.getStatusCode(), null)
                );
            }

            try {
                Map<String, Object> body = new ObjectMapper()
                        .readValue(res.getBody(), new TypeReference<Map<String, Object>>() {});

                if (body.containsKey("error") || body.containsKey("error_code")) {
                    throw new OAuth2AuthenticationException(
                            new OAuth2Error("invalid_token_response",
                                    "Zalo error: " + res.getBody(), null)
                    );
                }

                String accessToken = body.get("access_token") != null ? body.get("access_token").toString() : null;
                Object expiresInObj = body.get("expires_in");
                Long expiresIn;

                if (expiresInObj instanceof Number) {
                    expiresIn = ((Number) expiresInObj).longValue();
                } else if (expiresInObj instanceof String) {
                    expiresIn = Long.parseLong((String) expiresInObj);
                } else {
                    expiresIn = 0L;
                }

                if (accessToken == null) {
                    throw new OAuth2AuthenticationException(
                            new OAuth2Error("invalid_token_response",
                                    "Missing access_token from Zalo: " + res.getBody(), null)
                    );
                }

                return OAuth2AccessTokenResponse.withToken(accessToken)
                        .tokenType(OAuth2AccessToken.TokenType.BEARER)
                        .expiresIn(expiresIn.longValue())
                        .build();

            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("invalid_token_response",
                                "Cannot parse Zalo token response", null),
                        e
                );
            }
        };
    }
}
