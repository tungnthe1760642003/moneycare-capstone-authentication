package core.common.identity.authentication.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import core.common.identity.authentication.model.*;
import core.common.identity.authentication.repository.AuthIdentityRepository;
import core.common.identity.authentication.repository.RoleRepository;
import core.common.identity.authentication.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;


import java.time.OffsetDateTime;
import java.util.Optional;


@Service
@RequiredArgsConstructor
@Transactional
public class GoogleOAuth2UserService extends DefaultOAuth2UserService {


    private final UserRepository userRepository;
    private final AuthIdentityRepository authIdentityRepository;
    private final RoleRepository roleRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();


    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);


        String googleId = oauth2User.getAttribute("sub");
        String email = oauth2User.getAttribute("email");
        String name = oauth2User.getAttribute("name");
        String picture = oauth2User.getAttribute("picture");


        OffsetDateTime accessTokenExpAt = userRequest.getAccessToken().getExpiresAt() != null
                ? OffsetDateTime.ofInstant(userRequest.getAccessToken().getExpiresAt(), java.time.ZoneOffset.UTC)
                : null;


        Optional<AuthIdentity> identityOpt =
                authIdentityRepository.findByProviderAndProviderSubject(Provider.google, googleId);


        User user;
        if (identityOpt.isEmpty()) {
            // === Tạo User mới ===
            user = User.builder()
                    .username(email != null ? email : "google:" + googleId)
                    .firstName(name)
                    .avatarUrl(picture)
                    .status(User.Status.active)
                    .build();


            // Email chính
            if (email != null && !email.isBlank()) {
                UserEmail ue = UserEmail.builder()
                        .user(user)
                        .email(email)
                        .isPrimary(true)
                        .isVerified(true)
                        .createdAt(OffsetDateTime.now())
                        .build();
                user.getEmails().add(ue);
            }


            // AuthIdentity
            AuthIdentity ai = AuthIdentity.builder()
                    .user(user)
                    .provider(Provider.google)
                    .providerSubject(googleId)
                    .emailAtProvider(email)
                    .rawProfile(toJson(oauth2User.getAttributes()))
                    .accessTokenExpAt(accessTokenExpAt)
                    .lastSigninAt(OffsetDateTime.now())
                    .createdAt(OffsetDateTime.now())
                    .build();
            user.getAuthIdentities().add(ai);


            // Role mặc định USER
            Role role = roleRepository.findByCode(RoleCode.USER.getCode());
            UserRole ur = UserRole.builder()
                    .user(user)
                    .role(role)
                    .build();
            user.getUserRoles().add(ur);


            userRepository.save(user);


        } else {
            // === Đã có user ===
            AuthIdentity ai = identityOpt.get();
            ai.setLastSigninAt(OffsetDateTime.now());
            ai.setAccessTokenExpAt(accessTokenExpAt);


            user = ai.getUser();
            user.touchLogin();
            user.setAvatarUrl(picture);


            userRepository.save(user);
        }


        return oauth2User;
    }


    private String toJson(Object data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return "{}";
        }
    }
}