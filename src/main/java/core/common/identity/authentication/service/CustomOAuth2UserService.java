package core.common.identity.authentication.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import core.common.identity.authentication.model.*;
import core.common.identity.authentication.repository.AuthIdentityRepository;
import core.common.identity.authentication.repository.RoleRepository;
import core.common.identity.authentication.repository.UserRepository;
import core.common.identity.authentication.security.dto.RoleDTO;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final SeedDefaultsPostService seedDefaultsPostService;
    private final UserRepository userRepository;
    private final AuthIdentityRepository authIdentityRepository;
    private final RoleRepository roleRepository;
    private final RestTemplate zaloRestTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public CustomOAuth2UserService(
            SeedDefaultsPostService seedDefaultsPostService,
            UserRepository userRepository,
            AuthIdentityRepository authIdentityRepository,
            RoleRepository roleRepository,
            @Qualifier("zaloRestTemplate") RestTemplate zaloRestTemplate
    ) {
        this.seedDefaultsPostService = seedDefaultsPostService;
        this.userRepository = userRepository;
        this.authIdentityRepository = authIdentityRepository;
        this.roleRepository = roleRepository;
        this.zaloRestTemplate = zaloRestTemplate;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest req) throws OAuth2AuthenticationException {
        String registrationId = req.getClientRegistration().getRegistrationId();
        String traceId = UUID.randomUUID().toString().substring(0, 8);
        log.info("[OAUTH][{}] ▶ loadUser start | registrationId={}", traceId, registrationId);

        boolean newlyCreated = false;
        OAuth2User raw;

        // 1️⃣ Lấy profile từ provider
        if ("zalo".equalsIgnoreCase(registrationId)) {
            log.debug("[OAUTH][{}] Fetching Zalo profile...", traceId);
            Map<String, Object> zaloAttrs = fetchZaloProfile(req, traceId); // 🔹 truyền traceId vào
            log.info("[OAUTH][{}] Zalo attributes after fetch: {}", traceId, zaloAttrs); // 🔹 log attrs từ Zalo
            raw = new DefaultOAuth2User(Set.of(new SimpleGrantedAuthority("ROLE_USER")), zaloAttrs, "id");
        } else {
            raw = super.loadUser(req);
            log.trace("[OAUTH][{}] Raw provider attrs: {}", traceId, raw.getAttributes());
        }

        // 2️⃣ Chuẩn hoá attributes
        Provider provider = toProviderEnum(registrationId);
        ProviderAttrs p = switch (registrationId.toLowerCase(Locale.ROOT)) {
            case "google"   -> extractGoogle(raw.getAttributes());
            case "facebook" -> extractFacebook(raw.getAttributes());
            case "zalo"     -> extractZalo(raw.getAttributes());
            default -> throw new OAuth2AuthenticationException("Unsupported provider: " + registrationId);
        };
        String emailNorm = p.email() == null ? null : p.email().toLowerCase(Locale.ROOT);

        log.info(
                "[OAUTH][{}] Normalized attrs | provider={} subject={} email={} name={} picture={} phone={}",
                traceId, provider, p.subject(), emailNorm, p.name(), p.picture(), p.phone()
        ); // 🔹 log đầy đủ attrs sau normalize

        // 3️⃣ Tìm hoặc liên kết user
        OffsetDateTime accessTokenExpAt = req.getAccessToken().getExpiresAt() != null
                ? OffsetDateTime.ofInstant(req.getAccessToken().getExpiresAt(), ZoneOffset.UTC)
                : null;

        Optional<AuthIdentity> identityOpt = authIdentityRepository.findByProviderAndProviderSubject(provider, p.subject());
        User user;

        if (identityOpt.isPresent()) {
            AuthIdentity ai = identityOpt.get();
            log.debug("[OAUTH][{}] Existing identity found | userId={}", traceId, ai.getUser().getId());

            ai.setLastSigninAt(OffsetDateTime.now());
            ai.setAccessTokenExpAt(accessTokenExpAt);
            authIdentityRepository.save(ai);

            user = ai.getUser();
            user.touchLogin();
            if (p.picture() != null && (user.getAvatarUrl() == null || user.getAvatarUrl().isBlank())) {
                user.setAvatarUrl(p.picture());
            }
            attachPhoneIfNeeded(user, p.phone());
            userRepository.save(user);
        } else {
            log.info("[OAUTH][{}] Identity not found | try linking by email={}", traceId, emailNorm);
            user = findUserByEmailOrNull(emailNorm);

            if (user == null) {
                log.info("[OAUTH][{}] Creating new user for {}", traceId, emailNorm);
                user = User.builder()
                        .username(emailNorm != null ? emailNorm : (registrationId + ":" + p.subject()))
                        .firstName(p.name())
                        .avatarUrl(p.picture())
                        .status(User.Status.active)
                        .build();
                ensureCollectionsInitialized(user);
                userRepository.save(user);
                newlyCreated = true;

                if (emailNorm != null) {
                    UserEmail ue = UserEmail.builder()
                            .user(user).email(emailNorm).isPrimary(true).isVerified(true)
                            .createdAt(OffsetDateTime.now()).build();
                    user.getEmails().add(ue);
                }
                attachPhoneIfNeeded(user, p.phone());

                Role defaultRole = roleRepository.findByCode(RoleCode.USER.getCode());
                if (defaultRole != null) {
                    user.getUserRoles().add(UserRole.builder().user(user).role(defaultRole).build());
                }
                userRepository.save(user);
            } else {
                log.debug("[OAUTH][{}] Found existing user by email | id={}", traceId, user.getId());
                if (p.picture() != null && (user.getAvatarUrl() == null || user.getAvatarUrl().isBlank())) {
                    user.setAvatarUrl(p.picture());
                }
                attachPhoneIfNeeded(user, p.phone());
                userRepository.save(user);
            }

            // Tạo mới AuthIdentity
            AuthIdentity ai = AuthIdentity.builder()
                    .user(user)
                    .provider(provider)
                    .providerSubject(p.subject())
                    .emailAtProvider(emailNorm)
                    .rawProfile(toJson(raw.getAttributes()))
                    .accessTokenExpAt(accessTokenExpAt)
                    .lastSigninAt(OffsetDateTime.now())
                    .createdAt(OffsetDateTime.now())
                    .build();
            try {
                authIdentityRepository.save(ai);
            } catch (DataIntegrityViolationException race) {
                log.warn("[OAUTH][{}] AuthIdentity race | {}", traceId, race.getMessage());
                user = authIdentityRepository
                        .findByProviderAndProviderSubject(provider, p.subject())
                        .orElseThrow(() -> race)
                        .getUser();
            }
        }

        if (newlyCreated) {
            final String uid = user.getId().toString();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    try {
                        log.info("[OAUTH][{}] Post-seed defaults for user {}", traceId, uid);
                        seedDefaultsPostService.postSeedDefaults(uid, "vi-VN", null);
                    } catch (Exception e) {
                        log.error("[OAUTH][{}] Seed defaults failed for {}: {}", traceId, uid, e.getMessage(), e);
                    }
                }
            });
        }

        log.info("[OAUTH][{}] Completed | userId={} newlyCreated={}", traceId, user.getId(), newlyCreated);

        // 4️⃣ Tạo principal trả về
        Collection<? extends GrantedAuthority> authorities = extractAuthoritiesFromUser(user);
        Map<String, Object> principalAttrs = new HashMap<>(raw.getAttributes());

        return new CustomUserDetails(
                user.getId(),
                user.getUsername(),
                null,
                primaryEmailOf(user),
                user.getFirstName(),
                user.getLastName(),
                toRoleDTOs(user),
                authorities,
                principalAttrs
        );
    }


    /* ===== Helpers ===== */

    private String primaryEmailOf(User user) {
        if (user.getEmails() == null || user.getEmails().isEmpty()) return null;
        return user.getEmails().stream()
                .filter(e -> Boolean.TRUE.equals(e.getIsPrimary()))
                .map(UserEmail::getEmail)
                .findFirst()
                .orElseGet(() -> user.getEmails().iterator().next().getEmail());
    }


    private Set<RoleDTO> toRoleDTOs(User user) {
        if (user.getUserRoles() == null) return Set.of(new RoleDTO(null, "USER", "User"));
        return user.getUserRoles().stream()
                .map(UserRole::getRole)
                .filter(Objects::nonNull)
                .map(r -> new RoleDTO(r.getId(), r.getCode(), r.getName()))
                .collect(Collectors.toSet());
    }

    private Provider toProviderEnum(String registrationId) {
        for (Provider p : Provider.values()) if (p.name().equalsIgnoreCase(registrationId)) return p;
        throw new OAuth2AuthenticationException("Unsupported provider: " + registrationId);
    }

    private void ensureCollectionsInitialized(User user) {
        if (user.getEmails() == null) user.setEmails(new HashSet<>());
        if (user.getPhones() == null) user.setPhones(new HashSet<>());
        if (user.getUserRoles() == null) user.setUserRoles(new HashSet<>());
    }

    private User findUserByEmailOrNull(String email) {
        if (email == null || email.isBlank()) return null;
        return userRepository.findByEmailsEmail(email).orElse(null);
    }


    private void attachPhoneIfNeeded(User user, String phoneE164) {
        if (phoneE164 == null || phoneE164.isBlank()) return;
        ensureCollectionsInitialized(user);
        boolean exists = user.getPhones().stream().anyMatch(ph -> phoneE164.equals(ph.getPhoneE164()));
        if (!exists) {
            UserPhone up = UserPhone.builder()
                    .user(user).phoneE164(phoneE164).isPrimary(user.getPhones().isEmpty())
                    .isVerified(true).verifiedAt(OffsetDateTime.now())
                    .createdAt(OffsetDateTime.now()).build();
            user.getPhones().add(up);
        }
    }

    private Collection<? extends GrantedAuthority> extractAuthoritiesFromUser(User user) {
        if (user.getUserRoles() == null || user.getUserRoles().isEmpty())
            return Set.of(new SimpleGrantedAuthority("ROLE_USER"));
        return user.getUserRoles().stream()
                .map(UserRole::getRole).filter(Objects::nonNull)
                .map(Role::getCode).map(code -> "ROLE_" + code)
                .map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
    }

    /* ===== Zalo fetcher ===== */
    private Map<String, Object> fetchZaloProfile(OAuth2UserRequest req, String traceId) {
        String url = req.getClientRegistration().getProviderDetails().getUserInfoEndpoint().getUri();

        log.info("[OAUTH][{}] Zalo userinfo URL: {}", traceId, url);

        HttpHeaders headers = new HttpHeaders();
        // ⚠️ Không log access token để tránh lộ secret
        headers.set(core.common.identity.authentication.utils.CommonConstants.ACCESS_TOKEN,
                req.getAccessToken().getTokenValue());

        try {
            ResponseEntity<String> raw = zaloRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    String.class
            );

            log.info("[OAUTH][{}] Zalo userinfo response | status={} body={}",
                    traceId,
                    raw.getStatusCode(),
                    raw.getBody()
            ); // 🔹 log raw body Zalo trả về

            Map<String, Object> body;
            try {
                body = objectMapper.readValue(raw.getBody(), new TypeReference<>() {});
            } catch (Exception e) {
                log.error("[OAUTH][{}] Zalo userinfo parse failed: {}", traceId, e.getMessage(), e);
                throw new OAuth2AuthenticationException("Zalo userinfo parse failed: " + e.getMessage());
            }

            Map<String, Object> flat = new HashMap<>(body);
            Object picObj = body.get("picture");
            if (picObj instanceof Map<?,?> p1) {
                Object data = ((Map<?,?>) p1).get("data");
                if (data instanceof Map<?,?> p2) {
                    Object urlObj = ((Map<?,?>) p2).get("url");
                    if (urlObj != null) flat.put("picture", String.valueOf(urlObj));
                }
            }
            if (!flat.containsKey("phone_number") && flat.containsKey("phone")) {
                flat.put("phone_number", String.valueOf(flat.get("phone")));
            }

            // 🔹 log sau khi flatten
            log.debug("[OAUTH][{}] Zalo flattened attributes: {}", traceId, flat);

            if (flat.get("id") == null) {
                log.error("[OAUTH][{}] Zalo profile missing 'id' | finalAttrs={}", traceId, flat);
                throw new OAuth2AuthenticationException("Zalo profile missing 'id'");
            }
            return flat;
        } catch (OAuth2AuthenticationException ex) {
            // rethrow, đã log ở trên
            throw ex;
        } catch (Exception ex) {
            log.error("[OAUTH][{}] Zalo userinfo call failed: {}", traceId, ex.getMessage(), ex);
            throw new OAuth2AuthenticationException("Zalo userinfo call failed: " + ex.getMessage());
        }
    }

    /* ===== Provider mappers ===== */
    private record ProviderAttrs(String subject, String email, String name, String picture, String phone) {}

    private ProviderAttrs extractGoogle(Map<String, Object> a) {
        return new ProviderAttrs(str(a,"sub"), lower(str(a,"email")), str(a,"name"), str(a,"picture"), null);
    }
    @SuppressWarnings("unchecked")
    private ProviderAttrs extractFacebook(Map<String, Object> a) {
        String id = str(a,"id"), email = lower(str(a,"email")), name = str(a,"name"), picture = null;
        Object picObj = a.get("picture");
        if (picObj instanceof Map<?,?> p1) {
            Object data = p1.get("data");
            if (data instanceof Map<?,?> p2) picture = str((Map<String,Object>) p2, "url");
        }
        return new ProviderAttrs(id, email, name, picture, null);
    }
    private ProviderAttrs extractZalo(Map<String, Object> a) {
        return new ProviderAttrs(str(a,"id"), null, str(a,"name"), str(a,"picture"), str(a,"phone_number"));
    }

    private String str(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v != null ? String.valueOf(v) : null;
    }
    private String lower(String s) { return s == null ? null : s.toLowerCase(Locale.ROOT); }
    private String toJson(Object data) { try { return objectMapper.writeValueAsString(data); } catch (Exception e) { return "{}"; } }
}
