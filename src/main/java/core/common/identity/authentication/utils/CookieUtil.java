package core.common.identity.authentication.utils;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

public class CookieUtil {

    // Domain chung cho tất cả subdomain
    private static final String COOKIE_DOMAIN = ".money-care.com.vn";

    public static void setAuthCookie(String name, String value, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(true)  // HTTPS cần Secure
                .path("/")
                .maxAge(24 * 60 * 60)
                .sameSite("None")  // None cho cross-subdomain với HTTPS
                .domain(COOKIE_DOMAIN)  // Share cookie giữa các subdomain
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public static void deleteCookie(String name, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(0)
                .sameSite("None")
                .domain(COOKIE_DOMAIN)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
