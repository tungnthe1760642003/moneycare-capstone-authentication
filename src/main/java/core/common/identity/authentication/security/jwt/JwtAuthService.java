package core.common.identity.authentication.security.jwt;

import core.common.identity.authentication.exceptions.global.AccountBlockedException;
import core.common.identity.authentication.exceptions.global.AccountDeletedException;
import core.common.identity.authentication.exceptions.global.CustomNotFoundException;
import core.common.identity.authentication.model.User;
import core.common.identity.authentication.model.UserRole;
import core.common.identity.authentication.repository.UserRepository;
import core.common.identity.authentication.security.dto.*;
import core.common.identity.authentication.security.mapper.UserMapper;
import core.common.identity.authentication.security.service.UserService;
import core.common.identity.authentication.utils.CommonConstants;
import core.common.identity.authentication.utils.CookieUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JwtAuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final JwtTokenManager jwtTokenManager;
    private final AuthenticationManager authenticationManager;

    /** Login bằng email/username + password */
    public LoginResponse login(LoginRequest loginRequest,
                               HttpServletResponse response) {
        final String usernameOrEmail = loginRequest.getEmail();
        final String password = loginRequest.getPassword();

        // ✅ Tìm user TRƯỚC khi xác thực password
        User user;
        try {
            user = userService.findByUsername(usernameOrEmail);
        } catch (RuntimeException ex) {
            try {
                user = userService.findByEmail(usernameOrEmail);
            } catch (RuntimeException ex2) {
                throw new CustomNotFoundException("Không tìm thấy tài khoản với thông tin này");
            }
        }

        // ✅ Kiểm tra trạng thái tài khoản TRƯỚC khi xác thực password
        if (user.getStatus() == User.Status.blocked) {
            log.warn("[AUTH] Login attempt for blocked user: {}", usernameOrEmail);
            log.info("[AUTH] Throwing AccountBlockedException...");
            throw new AccountBlockedException("Tài khoản đã bị khóa");
        }
        if (user.getStatus() == User.Status.deleted) {
            log.warn("[AUTH] Login attempt for deleted user: {}", usernameOrEmail);
            log.info("[AUTH] Throwing AccountDeletedException...");
            throw new AccountDeletedException("Tài khoản đã bị xóa");
        }

        // ✅ Xác thực password
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(usernameOrEmail, password)
        );

        Set<RoleDTO> roleDtos = user.getUserRoles().stream()
                .map(UserRole::getRole)
                .map(r -> new RoleDTO(r.getId(), r.getCode(), r.getName()))
                .collect(Collectors.toSet());

        final String token = jwtTokenManager.generateToken(user, user.getUsername(), roleDtos);
        log.debug("[AUTH] Token generated (len={}) for userId={}", token.length(), user.getId());


        try {
            CookieUtil.setAuthCookie(CommonConstants.ACCESS_TOKEN, token, response);
            CookieUtil.deleteCookie("JSESSIONID", response);
        } catch (Exception e) {
            log.error("[AUTH] Failed to set auth cookie for userId={}: {}", user.getId(), e.getMessage(), e);
        }




        return new LoginResponse(
                null, null,
                System.currentTimeMillis() + jwtTokenManager.getExpirationMillis(),
                UserMapper.INSTANCE.toDto(user, roleDtos),
                user.getId()
        );
    }

    /** Dùng cho OAuth2 success: set cookie từ userId để đồng nhất luồng */
    public void setCookieForUserId(UUID userId, String name,
                                   HttpServletResponse response) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng"));

        Set<RoleDTO> roles = user.getUserRoles().stream()
                .map(UserRole::getRole)
                .map(r -> new RoleDTO(r.getId(), r.getCode(), r.getName()))
                .collect(Collectors.toSet());

        String token = jwtTokenManager.generateToken(user, name, roles);


        CookieUtil.setAuthCookie(CommonConstants.ACCESS_TOKEN, token, response);
        CookieUtil.deleteCookie("JSESSIONID", response);
        log.info("Set JWT cookie for userId={}", userId);
    }

}
