package core.common.identity.authentication.controller;

import core.common.identity.authentication.model.CustomUserDetails;
import core.common.identity.authentication.repository.UserRepository;
import core.common.identity.authentication.security.dto.UserDTO;
import core.common.identity.authentication.security.jwt.JwtTokenManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtTokenManager jwtTokenManager;
    private final UserRepository userRepository;

    /**
     * ✅ Validate token hợp lệ hay không
     */
    @PostMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("[AUTH] 🔍 /auth/validate called");

        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("[AUTH] Missing or invalid Authorization header");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Missing Authorization header");
            }

            String raw = authHeader.substring(7).trim();

            raw = raw.replaceAll("\\s+", ".");

            log.debug("[AUTH] Clean token={}...", raw.substring(0, Math.min(15, raw.length())));

            boolean isValid = jwtTokenManager.validateToken(raw);


            log.info("[AUTH] ✅ Token validation result: {}", isValid);

            return ResponseEntity.ok(isValid);
        } catch (Exception e) {
            log.error("[AUTH] ❌ Token validation failed: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
        }
    }

    /**
     * ✅ API debug kiểm tra số lượng user trong DB
     */
    @GetMapping("/debug/user-count")
    public ResponseEntity<?> getUserCount() {
        log.info("[AUTH] 🧩 /auth/debug/user-count called");

        try {
            long count = userRepository.count();
            log.info("[AUTH] 📊 Total users in database: {}", count);
            return ResponseEntity.ok("Total users: " + count);
        } catch (Exception e) {
            log.error("[AUTH] 💥 Error counting users: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error: " + e.getMessage());
        }
    }

    /**
     * ✅ Trả về thông tin user hiện tại (dựa vào token)
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(Authentication authentication) {
        log.info("[AUTH] 👤 /auth/me called");

        try {
            if (authentication == null) {
                log.warn("[AUTH] ⚠️ No Authentication found (user chưa đăng nhập)");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not authenticated");
            }

            log.debug("[AUTH] Authentication class: {}, name: {}",
                    authentication.getClass().getSimpleName(),
                    authentication.getName());

            if (!(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
                log.warn("[AUTH] ⚠️ Principal is not CustomUserDetails → actual: {}", authentication.getPrincipal());
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid principal type");
            }

            log.info("[AUTH] ✅ Authenticated user: {} (ID={}, roles={})",
                    userDetails.getUsername(),
                    userDetails.getId(),
                    userDetails.getRoles());

            // build DTO
            UserDTO response = UserDTO.builder()
                    .id(userDetails.getId())
                    .email(userDetails.getEmail())
                    .username(userDetails.getUsername())
                    .firstName(userDetails.getFirstName())
                    .lastName(userDetails.getLastName())
                    .roles(userDetails.getRoles())
                    .build();

            log.debug("[AUTH] 📦 Sending user DTO → {}", response.getEmail());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("[AUTH] 💥 Error retrieving current user: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error retrieving user info: " + e.getMessage());
        }
    }
}
