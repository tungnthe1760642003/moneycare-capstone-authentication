package core.common.identity.authentication.security.service;

import core.common.identity.authentication.model.CustomUserDetails;
import core.common.identity.authentication.security.dto.AuthenticatedUserDto;
import core.common.identity.authentication.tenant.TenantContext;
import core.common.identity.authentication.utils.CommonConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final String USERNAME_OR_PASSWORD_INVALID = "Tên đăng nhập hoặc mật khẩu không chính xác";
    private final UserService userService;

    @Override
    public UserDetails loadUserByUsername(String usernameOrEmail) {
        if (TenantContext.getTenant() == null) {
            TenantContext.setTenant(CommonConstants.TENANT_DEFAULT);
        }

        log.debug("🔍 Loading user by username/email '{}' under tenant: {}", usernameOrEmail, TenantContext.getTenant());

        AuthenticatedUserDto authenticatedUser = null;

        try {
            authenticatedUser = userService.findAuthenticatedUserByUsername(usernameOrEmail);
        } catch (RuntimeException e) {
            try {
                authenticatedUser = userService.findAuthenticatedUserByEmail(usernameOrEmail);
            } catch (RuntimeException ignored) {}
        }

        if (Objects.isNull(authenticatedUser)) {
            throw new UsernameNotFoundException(USERNAME_OR_PASSWORD_INVALID);
        }

        // Nếu tài khoản tạo qua Google/Zalo chưa có mật khẩu cục bộ, chặn đăng nhập kiểu password
        if (authenticatedUser.getPassword() == null || authenticatedUser.getPassword().isBlank()) {
            throw new UsernameNotFoundException("Tài khoản đăng nhập bằng Google/Zalo, vui lòng dùng đăng nhập xã hội");
        }

        var authorities = authenticatedUser.getRoles().stream()
                .map(roleDto -> new SimpleGrantedAuthority("ROLE_" + roleDto.getCode()))
                .toList();

        return new CustomUserDetails(
                authenticatedUser.getId(),
                authenticatedUser.getUsername(),
                authenticatedUser.getPassword() != null ? authenticatedUser.getPassword() : "",
                authenticatedUser.getEmail(),
                authenticatedUser.getFirstname(),
                authenticatedUser.getLastname(),
                authenticatedUser.getRoles(),
                authorities,
                Map.of()
        );

    }

    /** ✅ DÙNG CHO JWT FILTER: nạp user theo ID (ổn định nhất) */
    public UserDetails loadUserById(UUID userId) {
        if (TenantContext.getTenant() == null) {
            TenantContext.setTenant(CommonConstants.TENANT_DEFAULT);
        }
        log.debug("🔍 Loading user by ID {} under tenant: {}", userId, TenantContext.getTenant());

        AuthenticatedUserDto authenticatedUser = userService.findAuthenticatedUserById(userId);
        if (authenticatedUser == null) {
            throw new UsernameNotFoundException("Không tìm thấy người dùng");
        }

        var authorities = authenticatedUser.getRoles().stream()
                .map(roleDto -> new SimpleGrantedAuthority("ROLE_" + roleDto.getCode()))
                .toList();

        return new CustomUserDetails(
                authenticatedUser.getId(),
                authenticatedUser.getUsername(),
                authenticatedUser.getPassword() != null ? authenticatedUser.getPassword() : "",
                authenticatedUser.getEmail(),
                authenticatedUser.getFirstname(),
                authenticatedUser.getLastname(),
                authenticatedUser.getRoles(),
                authorities,
                Map.of()
        );

    }
}
