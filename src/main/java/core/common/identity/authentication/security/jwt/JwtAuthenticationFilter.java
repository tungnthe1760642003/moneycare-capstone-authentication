package core.common.identity.authentication.security.jwt;

import com.auth0.jwt.interfaces.DecodedJWT;
import core.common.identity.authentication.security.service.UserDetailsServiceImpl;
import core.common.identity.authentication.tenant.TenantContext;
import core.common.identity.authentication.utils.CommonConstants;
import core.common.identity.authentication.utils.ResponseUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenManager jwtTokenManager;
    private final UserDetailsServiceImpl userDetailsService; // có loadUserById(UUID)

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {

        String requestUri = request.getRequestURI();
        String method = request.getMethod();
        log.debug("[JWT] ===> Start filter for [{} {}]", method, requestUri);
        try {
            // 1) Tenant
            String tenantId = request.getHeader(CommonConstants.TENANT_HEADER);
            if (!StringUtils.hasText(tenantId)) tenantId = CommonConstants.TENANT_DEFAULT;
            TenantContext.setTenant(tenantId);
            log.debug("[JWT] Tenant resolved: {}", tenantId);


            // 2) Chỉ xử lý JWT khi: có token VÀ chưa có Authentication trong context
            String token = extractToken(request);
            SecurityContext ctx = SecurityContextHolder.getContext();

            if (StringUtils.hasText(token)) {
                log.debug("[JWT] Token extracted (len={}): {}", token.length(), token.substring(0, Math.min(15, token.length())) + "...");
            } else {
                log.trace("[JWT] No token found in request");
            }

            if (StringUtils.hasText(token) && ctx.getAuthentication() == null) {
                // 2.1 verify
                DecodedJWT jwt;
                try {
                    log.debug("[JWT] Verifying token...");
                    jwt = jwtTokenManager.verifyAndDecode(token);
                    log.debug("[JWT] Token verified successfully.");
                } catch (Exception e) {
                    log.warn("[JWT] Token verification failed: {}", e.getMessage());
                    ResponseUtils.sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid JWT token");
                    return; // đã trả 401 → dừng
                }

                // 2.2 tenant check
                String tokenTenant = jwtTokenManager.extractTenant(jwt);
                log.debug("[JWT] Token tenant: {}", tokenTenant);
                if (StringUtils.hasText(tokenTenant)
                        && !Objects.equals(tokenTenant, CommonConstants.TENANT_DEFAULT)
                        && !Objects.equals(tokenTenant, tenantId)) {
                    log.warn("[JWT] Tenant mismatch. Header tenant: {}, Token tenant: {}", tenantId, tokenTenant);
                    ResponseUtils.sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid tenant");
                    return;
                }

                // 2.3 userId + set Authentication
                UUID userId = jwtTokenManager.extractUserId(jwt);
                if (userId == null) {
                    log.warn("[JWT] Missing userId in token payload");
                    ResponseUtils.sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid token payload");
                    return;
                }
                log.debug("[JWT] Loading user by id: {}", userId);

                UserDetails userDetails = userDetailsService.loadUserById(userId);
                var auth = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                ctx.setAuthentication(auth);
                log.info("[JWT] ✅ Authenticated userId: {} (tenant: {}, uri: {})", userId, tenantId, requestUri);
            }

            // 3) Trường hợp còn lại (không token, hoặc đã có auth từ filter khác như OAuth2) → cứ đi tiếp
            chain.doFilter(request, response);

        } catch (Exception ex) {
            log.warn("JWT token error: {}", ex.getMessage(), ex);
            ResponseUtils.sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
        } finally {
            TenantContext.clear();
            log.trace("[JWT] TenantContext cleared for [{}]", requestUri);
        }
    }

    private String extractToken(HttpServletRequest request) {
        // 1) Authorization: Bearer
        String h = request.getHeader("Authorization");
        if (StringUtils.hasText(h) && h.startsWith("Bearer ")) {
            log.trace("[JWT] Extracted token from Authorization header");
            return h.substring(7);
        }

        // 2) Cookie
        if (request.getCookies() != null) {
            String cookieToken = Arrays.stream(request.getCookies())
                    .filter(c -> CommonConstants.ACCESS_TOKEN.equals(c.getName()))
                    .map(Cookie::getValue)
                    .findFirst()
                    .orElse(null);
            if (cookieToken != null) log.trace("[JWT] Extracted token from cookie");
            return cookieToken;
        }

        return null;
    }
}
