package core.common.identity.authentication.service;

import core.common.identity.authentication.configuration.OAuth2RedirectProperties;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * ✅ Handler để xử lý khi OAuth2 login thất bại (user cancel, error, v.v.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final OAuth2RedirectProperties redirectProperties;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException, ServletException {

        String errorMessage = "Authentication failed";
        String errorCode = "auth_failed";

        if (exception instanceof OAuth2AuthenticationException oauth2Exception) {
            if (oauth2Exception.getError() != null) {
                String codeFromError = oauth2Exception.getError().getErrorCode();
                if (codeFromError != null && !codeFromError.isBlank()) {
                    errorCode = codeFromError;
                }
                String desc = oauth2Exception.getError().getDescription();
                if (desc != null && !desc.isBlank()) {
                    errorMessage = desc;
                } else if (oauth2Exception.getMessage() != null && !oauth2Exception.getMessage().isBlank()) {
                    errorMessage = oauth2Exception.getMessage();
                }
            } else if (oauth2Exception.getMessage() != null) {
                errorMessage = oauth2Exception.getMessage();
            }
        } else if (exception != null && exception.getMessage() != null) {
            errorMessage = exception.getMessage();
        }

        // ✅ Đảm bảo không null
        if (errorMessage == null) {
            errorMessage = "";
        }

        log.warn("❌ OAuth2 login failed: code={}, message={}", errorCode, errorMessage);

        String locale = extractLocaleFromRequest(request);

        String encodedMessage = URLEncoder.encode(errorMessage, StandardCharsets.UTF_8);
        String failurePathWithParams = String.format(
            "%s?error=%s&message=%s",
            redirectProperties.getFailurePath(),
            errorCode,
            encodedMessage
        );
        String redirectUrl = redirectProperties.buildRedirectUrl(locale, failurePathWithParams);

        log.info("🌐 Redirecting to: {}", redirectUrl);
        response.sendRedirect(redirectUrl);
    }

    
    /**
     * Trích xuất locale (vi/en) từ request
     * - Ưu tiên: session attribute "locale"
     * - Fallback 1: referer header (từ URL ban đầu)
     * - Fallback 2: mặc định "vi"
     */
    private String extractLocaleFromRequest(HttpServletRequest request) {
        // 1. Kiểm tra session attribute
        Object sessionLocale = request.getSession(false) != null 
            ? request.getSession(false).getAttribute("locale") 
            : null;
        if (sessionLocale != null) {
            String locale = sessionLocale.toString();
            if ("vi".equals(locale) || "en".equals(locale)) {
                return locale;
            }
        }
        
        // 2. Kiểm tra referer header
        String referer = request.getHeader("Referer");
        if (referer != null) {
            if (referer.contains("/vi/")) {
                return "vi";
            } else if (referer.contains("/en/")) {
                return "en";
            }
        }
        
        // 3. Mặc định
        return "vi";
    }
}
