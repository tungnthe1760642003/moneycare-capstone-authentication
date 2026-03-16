package core.common.identity.authentication.model;

import core.common.identity.authentication.security.dto.RoleDTO;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Getter
public class CustomUserDetails implements UserDetails, OAuth2User {

    private final UUID id;
    private final String username;
    private final String password; // null cho OAuth2
    private final String email;
    private final String firstName;
    private final String lastName;
    private final Set<RoleDTO> roles;
    private final Collection<? extends GrantedAuthority> authorities;

    // attributes từ provider (Google/Facebook/Zalo), có thể rỗng
    private final Map<String, Object> attributes;

    public CustomUserDetails(
            UUID id,
            String username,
            String password,
            String email,
            String firstName,
            String lastName,
            Set<RoleDTO> roles,
            Collection<? extends GrantedAuthority> authorities,
            Map<String, Object> attributes
    ) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.roles = roles;
        this.authorities = authorities;
        this.attributes = attributes == null ? Map.of() : attributes;
    }

    // ===== OAuth2User =====
    @Override public Map<String, Object> getAttributes() { return attributes; }
    @Override public String getName() { return id != null ? id.toString() : username; }

    // ===== UserDetails =====
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
