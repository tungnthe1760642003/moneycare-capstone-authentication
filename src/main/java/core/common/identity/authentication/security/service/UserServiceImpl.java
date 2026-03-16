package core.common.identity.authentication.security.service;

import core.common.identity.authentication.client.feign.UserManagementClient;
import core.common.identity.authentication.exceptions.OtpException;
import core.common.identity.authentication.model.*;
import core.common.identity.authentication.repository.PasswordCredentialRepository;
import core.common.identity.authentication.repository.RoleRepository;
import core.common.identity.authentication.repository.UserRepository;
import core.common.identity.authentication.security.dto.*;
import core.common.identity.authentication.security.mapper.UserMapper;
import core.common.identity.authentication.service.*;
import core.common.identity.authentication.utils.GeneralMessageAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import core.common.identity.authentication.security.event.UserRegisteredEvent;
import org.springframework.context.ApplicationEventPublisher;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private static final String REGISTRATION_SUCCESSFUL = "registered_successfully";
    private static final String OTP_SENT_SUCCESSFULLY = "otp_sent_successfully";
    private static final String OTP_VERIFIED_SUCCESSFULLY = "otp_verified_successfully";
    private final UserManagementClient userManagementClient;
    private final ApplicationEventPublisher publisher;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BCryptPasswordEncoder bCryptPasswordEncoder;
    private final UserValidationService userValidationService;
    private final GeneralMessageAccessor generalMessageAccessor;
    private final OtpService otpService;
    private final PendingRegistrationService pendingRegistrationService;
    private final EmailService emailService;
    private final PasswordCredentialRepository passwordCredentialRepository;

    // ==================== Tìm kiếm cơ bản ====================
    @Override
    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản với tên đăng nhập: " + username));
    }

    @Override
    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return userRepository.findByEmailsEmail(email)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản với email: " + email));
    }

    // ==================== Đăng ký thường ====================
    @Override
    @Transactional
    public RegistrationResponse registration(RegistrationRequest registrationRequest) {
        // Normalize email to lowercase
        String email = registrationRequest.getEmail().toLowerCase().trim();
        registrationRequest.setEmail(email);

        userValidationService.validateUser(registrationRequest);

        pendingRegistrationService.storeRegistrationData(email, registrationRequest);

        try {
            OtpRequest otpRequest = otpService.generateAndSendOtp(
                    email,
                    "email",
                    "EMAIL",
                    OtpPurpose.SIGNUP
            );

            String otpSentMessage = generalMessageAccessor.getMessage(null, OTP_SENT_SUCCESSFULLY);
            return new RegistrationResponse(
                    otpSentMessage,
                    true,
                    otpRequest.getCodeHint(),
                    otpRequest.getExpiresAt().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            );

        } catch (OtpException e) {
            // Rate limit hoặc cooldown - không xóa pending data
            log.warn("OTP rate limit for registration {}: {}", email, e.getMessage());
            throw e;
        } catch (Exception e) {
            pendingRegistrationService.removeRegistrationData(email);
            log.error("Failed to send OTP for registration: {}", e.getMessage());
            throw new RuntimeException("Gửi mã xác thực thất bại. Vui lòng thử lại.");
        }
    }

    @Override
    @Transactional
    public OtpVerificationResponse verifyRegistrationOtp(String email, String otpCode) {
        // Normalize email to lowercase (should already be normalized from controller)
        String normalizedEmail = email.toLowerCase().trim();
        
        try {
            // Nếu OTP sai / hết lượt / expired -> sẽ ném OtpException
            otpService.verifyOtp(normalizedEmail, OtpPurpose.SIGNUP, otpCode);

            // Nếu không ném, OTP hợp lệ
            RegistrationRequest registrationRequest = pendingRegistrationService.getRegistrationData(normalizedEmail);
            if (registrationRequest == null) {
                return new OtpVerificationResponse(false, "Không tìm thấy dữ liệu đăng ký. Vui lòng thử lại.");
            }

            try {
                User user = createUserFromRegistrationRequest(registrationRequest);

                pendingRegistrationService.removeRegistrationData(email);
                emailService.sendWelcomeEmail(email, user.getFirstName());
                String successMessage = generalMessageAccessor.getMessage(null, user.getId().toString());
                log.info("User {} registered successfully after OTP verification!", email);
                publisher.publishEvent(new UserRegisteredEvent(user.getId().toString(), "vi-VN", null));
                return new OtpVerificationResponse(true, successMessage);

            } catch (Exception e) {
                log.error("Error creating user after OTP verification: {}", e.getMessage(), e);
                return new OtpVerificationResponse(false, "Error completing registration. Please try again.");
            }

        } catch (OtpException ex) {
            return new OtpVerificationResponse(false, ex.getMessage());
        }
    }


    private User createUserFromRegistrationRequest(RegistrationRequest registrationRequest) {
        User user = User.builder()
                .username(registrationRequest.getUsername())
                .status(User.Status.active)
                .build();

        UserEmail userEmail = UserEmail.builder()
                .user(user)
                .email(registrationRequest.getEmail())
                .isPrimary(true)
                .isVerified(true)
                .build();
        user.getEmails().add(userEmail);

        PasswordCredential credential = PasswordCredential.builder()
                .user(user)
                .passwordHash(bCryptPasswordEncoder.encode(registrationRequest.getPassword()))
                .passwordVersion(1)
                .mustChangePassword(false)
                .build();
        user.setPasswordCredential(credential);

        Role defaultRole = roleRepository.findByCode(RoleCode.USER.getCode());
        if (defaultRole == null)
            throw new RuntimeException("Không tìm thấy role mặc định trong hệ thống");

        User savedUser = userRepository.save(user);

        // ✅ Tạo UserRole kèm composite key
        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(defaultRole);

        UserRoleId userRoleId = new UserRoleId();
        userRoleId.setUserId(savedUser.getId());
        userRoleId.setRoleId(defaultRole.getId());
        userRole.setId(userRoleId);

        savedUser.getUserRoles().add(userRole);
        userRepository.save(savedUser);

        return savedUser;
    }

    // ==================== Social Login: Google / OAuth2 ====================
    @Override
    @Transactional
    public User createGoogleUser(String email) {
        // 1️⃣ Nếu user đã tồn tại → chỉ return user cũ
        return userRepository.findByEmailsEmail(email)
                .orElseGet(() -> {
                    // 2️⃣ Nếu chưa có → tạo user mới
                    User user = new User();
                    user.setUsername(email);
                    user.setFirstName(email.substring(0, email.indexOf("@")));
                    user.setStatus(User.Status.active);

                    UserEmail userEmail = new UserEmail();
                    userEmail.setEmail(email);
                    userEmail.setIsPrimary(true);
                    userEmail.setIsVerified(true);
                    userEmail.setCreatedAt(OffsetDateTime.now());
                    userEmail.setUser(user);
                    user.getEmails().add(userEmail);

                    Role role = roleRepository.findByCode(RoleCode.USER.getCode());
                    if (role == null)
                        throw new RuntimeException("Không tìm thấy role mặc định trong hệ thống");

                    // ✅ Lưu user trước
                    User savedUser = userRepository.save(user);

                    // ✅ Gán role
                    UserRoleId id = new UserRoleId();
                    id.setUserId(savedUser.getId());
                    id.setRoleId(role.getId());

                    UserRole userRole = new UserRole();
                    userRole.setId(id);
                    userRole.setUser(savedUser);
                    userRole.setRole(role);
                    savedUser.getUserRoles().add(userRole);
                    userRepository.save(savedUser);

                    log.info("✅ Created new Google user {} with role {}", email, role.getCode());
                    return savedUser;
                });
    }

    // ==================== Đổi mật khẩu ====================
    @Override
    @Transactional
    public void updatePasswordByEmail(String email, String newPassword) {
        User user = userRepository.findByEmailsEmail(email)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản với email: " + email));

        if (user.getPasswordCredential() == null) {
            throw new RuntimeException("User does not have a password credential");
        }

        user.getPasswordCredential().setPasswordHash(bCryptPasswordEncoder.encode(newPassword));
        user.getPasswordCredential().setPasswordVersion(
                user.getPasswordCredential().getPasswordVersion() + 1
        );
        user.getPasswordCredential().setMustChangePassword(false);
        userRepository.save(user);
    }
    @Override
    public boolean hasLocalPassword(String email) {
        // đảm bảo user tồn tại (giữ nguyên hành vi cũ nếu bạn muốn ném lỗi khi không có user)
        userRepository.findByEmailsEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));

        return passwordCredentialRepository.existsLocalPasswordByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUserDto findAuthenticatedUserById(UUID userId) {
        // 1) Tìm user kèm roles
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy người dùng"));

        ensureActive(user);

        // 2) Map Role -> RoleDTO
        Set<RoleDTO> roleDtos = user.getUserRoles().stream()
                .map(UserRole::getRole)
                .map(r -> new RoleDTO(r.getId(), r.getCode(), r.getName()))
                .collect(Collectors.toSet());

        // 3) Email chính (ưu tiên isPrimary)
        String primaryEmail = null;
        if (user.getEmails() != null && !user.getEmails().isEmpty()) {
            primaryEmail = user.getEmails().stream()
                    .filter(e -> Boolean.TRUE.equals(e.getIsPrimary()))
                    .map(UserEmail::getEmail)
                    .findFirst()
                    .orElseGet(() -> user.getEmails().iterator().next().getEmail());
        }

        // 4) Lấy password hash đúng (nếu có)
        String passwordHash = (user.getPasswordCredential() != null
                && user.getPasswordCredential().getPasswordHash() != null)
                ? user.getPasswordCredential().getPasswordHash()
                : "";

        // 5) Build DTO cho UserDetails
        return AuthenticatedUserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .password(passwordHash)
                .email(primaryEmail)
                .firstname(user.getFirstName())
                .lastname(user.getLastName())
                .roles(roleDtos)
                .build();
    }


    // ==================== Helper ====================
    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUserDto findAuthenticatedUserByUsername(String username) {
        User user = findByUsername(username);
        ensureActive(user);
        return UserMapper.INSTANCE.convertToAuthenticatedUserDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUserDto findAuthenticatedUserByEmail(String email) {
        User user = findByEmail(email);
        ensureActive(user);
        return UserMapper.INSTANCE.convertToAuthenticatedUserDto(user);
    }

    private void ensureActive(User user) {
        if (User.Status.active.equals(user.getStatus())) return;

        // Trả thông báo rõ ràng để client biết trạng thái tài khoản
        if (User.Status.blocked.equals(user.getStatus())) {
            throw new UsernameNotFoundException("Tài khoản đã bị khóa");
        }
        if (User.Status.deleted.equals(user.getStatus())) {
            throw new UsernameNotFoundException("Tài khoản đã bị xóa");
        }
        throw new UsernameNotFoundException("Tài khoản không hoạt động");
    }
}
