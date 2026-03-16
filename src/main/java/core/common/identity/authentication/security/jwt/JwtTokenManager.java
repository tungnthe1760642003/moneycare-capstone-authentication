package core.common.identity.authentication.security.jwt;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import core.common.identity.authentication.model.User;
import core.common.identity.authentication.security.dto.RoleDTO;
import core.common.identity.authentication.tenant.TenantContext;
import core.common.identity.authentication.utils.CommonConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenManager {

    private final JwtProperties jwtProperties;

    /** Tạo JWT: sub = userId để đồng nhất với OAuth2 flow */
    public String generateToken(User user, String name, Set<RoleDTO> roles) {
        String tenant = TenantContext.getTenant() != null
                ? TenantContext.getTenant()
                : CommonConstants.TENANT_DEFAULT;

        List<String> roleNames = roles.stream().map(RoleDTO::getCode).toList();

        long expMillis = jwtProperties.getExpirationMinute() * 60 * 1000L;
        Date iat = new Date();
        Date exp = new Date(iat.getTime() + expMillis);
        log.debug("[JWT] Generated token for userId={}, tenant={}, roles={}, exp={} ({} min)",
                user.getId(), tenant, roleNames, exp, jwtProperties.getExpirationMinute());

        return JWT.create()
                .withSubject(user.getId().toString())
                .withIssuer(jwtProperties.getIssuer())
                .withClaim("userId", user.getId().toString())
                .withClaim("name", name)
                .withClaim("roles", roleNames)
                .withClaim("tenantId", tenant)
                .withClaim("userName", user.getUsername())
                .withIssuedAt(iat)
                .withExpiresAt(exp)
                .sign(Algorithm.HMAC256(jwtProperties.getSecretKey().getBytes()));

    }

    public long getExpirationMillis() {
        return jwtProperties.getExpirationMinute() * 60 * 1000L;
    }

    public DecodedJWT verifyAndDecode(String token) {
        log.trace("[JWT] Verifying token (len={}): {}", token.length(), token.substring(0, Math.min(10, token.length())) + "...");
        Algorithm algorithm = Algorithm.HMAC256(jwtProperties.getSecretKey().getBytes());
        JWTVerifier verifier = JWT
                .require(algorithm)
                .withIssuer(jwtProperties.getIssuer())
                .acceptLeeway(60) // clock skew 60s
                .build();
        return verifier.verify(token);
    }

    public UUID extractUserId(DecodedJWT jwt) {
        String raw = jwt.getSubject();
        if (raw == null || raw.isBlank()) {
            raw = jwt.getClaim("userId").asString(); // fallback
            log.trace("[JWT] Extracted userId: {}", raw);
        }
        try { return raw == null ? null : UUID.fromString(raw); }
        catch (IllegalArgumentException e) { return null; }
    }

    public String extractTenant(DecodedJWT jwt) {
        return jwt.getClaim("tenantId").asString();
    }

    public boolean validateToken(String token) {
        try {
            verifyAndDecode(token);
            return true;
        } catch (JWTVerificationException e) {
            log.warn("⚠️ JWT validation failed: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            log.warn("⚠️ JWT unexpected error: {}", e.getMessage(), e);
            return false;
        }
    }
}
