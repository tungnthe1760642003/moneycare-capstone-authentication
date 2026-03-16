package core.common.identity.authentication.service;

import core.common.identity.authentication.exceptions.OtpException;
import core.common.identity.authentication.model.*;
import core.common.identity.authentication.repository.OtpAttemptRepository;
import core.common.identity.authentication.repository.OtpRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Implementation of OtpService
 *
 * @author Duc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OtpServiceImpl implements OtpService {

    private final OtpRequestRepository otpRequestRepository;
    private final OtpAttemptRepository otpAttemptRepository;
    private final EmailService emailService;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public OtpRequest generateAndSendOtp(String identityValue, String identityKind,
                                       String channel, OtpPurpose purpose) {
        
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime fiveMinutesAgo = now.minusMinutes(5);
        
        // Rate limit: Check OTP gần nhất trong 5 phút
        // Nếu đã gửi >= 5 lần (resendCount + 1 lần đầu) → block
        List<OtpRequest> recentOtps = otpRequestRepository
            .findRecentUnverifiedByIdentityAndPurpose(identityValue, purpose);
        
        int inheritedResendCount = 0;
        OtpRequest latestOtp = recentOtps.isEmpty() ? null : recentOtps.get(0);
        
        if (latestOtp != null) {
            boolean isRecent = latestOtp.getLastSentAt() != null 
                ? latestOtp.getLastSentAt().isAfter(fiveMinutesAgo)
                : latestOtp.getCreatedAt().isAfter(fiveMinutesAgo);
            
            if (isRecent) {
                int totalSends = latestOtp.getResendCount() + 1; // +1 cho lần gửi đầu tiên
                if (totalSends >= 5) {
                    log.warn("Rate limit exceeded for {} - {} sends in last 5 minutes", 
                        identityValue, totalSends);
                    throw new OtpException("OTP_RATE_LIMIT", 
                        "Bạn đã yêu cầu OTP quá nhiều lần. Vui lòng thử lại sau 5 phút.");
                }
                // Kế thừa resendCount + 1 cho lần gửi mới này
                inheritedResendCount = latestOtp.getResendCount() + 1;
            }
        }

        // Revoke any existing pending OTP for this identity and purpose
        List<OtpRequest> existingRequests = otpRequestRepository
            .findByIdentityValueAndPurposeAndStatus(identityValue, purpose, OtpStatus.PENDING);
        
        if (!existingRequests.isEmpty()) {
            for (OtpRequest existing : existingRequests) {
                existing.setStatus(OtpStatus.REVOKED);
                existing.setRevokedAt(now);
            }
            otpRequestRepository.saveAll(existingRequests);
        }

        // Generate OTP code
        String otpCode = generateOtpCode();
        String hashedCode = passwordEncoder.encode(otpCode);

        // Parse channel string to enum
        OtpChannel otpChannel = OtpChannel.fromValue(channel);

        // Create new OTP request
        OtpRequest otpRequest = OtpRequest.builder()
            .identityKind(identityKind)
            .identityValue(identityValue)
            .channel(otpChannel)
            .purpose(purpose)
            .codeHash(hashedCode)
            .codeLength(6)
            .codeHint(otpCode.substring(0, 2) + "****")
            .status(OtpStatus.PENDING)
            .createdAt(now)
            .expiresAt(now.plusMinutes(5))
            .lastSentAt(now)
            .attemptCount(0)
            .maxAttempts(5)
            .resendCount(inheritedResendCount)
            .build();

        try {
            // Send OTP
            if (OtpChannel.EMAIL.equals(otpChannel)) {
                emailService.sendOtpEmail(identityValue, otpCode, purpose);
                log.info("OTP sent successfully to {} via {} for purpose {}", 
                    identityValue, channel, purpose);
            }
            
            otpRequest = otpRequestRepository.save(otpRequest);
            return otpRequest;
            
        } catch (Exception e) {
            log.error("Failed to send OTP to {}: {}", identityValue, e.getMessage());
            otpRequest.setStatus(OtpStatus.REVOKED);
            otpRequest.setRevokedAt(ZonedDateTime.now());
            otpRequestRepository.save(otpRequest);
            throw new RuntimeException("Gửi OTP thất bại. Vui lòng thử lại.");
        }
    }

    @Override
    @Transactional(noRollbackFor = OtpException.class)
    public void verifyOtp(String identityValue, OtpPurpose purpose, String otpCode) throws OtpException {
        List<OtpRequest> otpRequests = otpRequestRepository
                .findByIdentityValueAndPurposeAndStatus(identityValue, purpose, OtpStatus.PENDING);

        if (otpRequests.isEmpty()) {
            log.warn("No pending OTP found for {} with purpose {}", identityValue, purpose);
            throw new OtpException("OTP_NOT_FOUND", "Vui lòng bấm 'Gửi lại mã' để nhận mã mới.");
        }

        OtpRequest otpRequest = otpRequests.get(0);

        // Check expiration
        if (otpRequest.isExpired()) {
            log.warn("OTP expired for {} with purpose {}", identityValue, purpose);
            otpRequest.setStatus(OtpStatus.EXPIRED);
            otpRequestRepository.save(otpRequest);
            throw new OtpException("OTP_EXPIRED", "Vui lòng bấm 'Gửi lại mã' để nhận mã mới.");
        }

        // Check max attempts BEFORE incrementing
        if (otpRequest.getAttemptCount() >= otpRequest.getMaxAttempts()) {
            log.warn("Max attempts already reached for {} with purpose {}", identityValue, purpose);
            otpRequest.setStatus(OtpStatus.REVOKED);
            otpRequest.setRevokedAt(ZonedDateTime.now());
            otpRequestRepository.save(otpRequest);
            throw new OtpException("OTP_MAX_ATTEMPTS", "Bạn đã nhập sai quá nhiều lần. Vui lòng bấm 'Gửi lại mã' để nhận mã mới.");
        }

        // Update attempt count
        otpRequest.setAttemptCount(otpRequest.getAttemptCount() + 1);
        otpRequest.setLastAttemptAt(ZonedDateTime.now());
        otpRequestRepository.save(otpRequest); // Lưu attempt count trước

        // Verify OTP
        boolean isValid = passwordEncoder.matches(otpCode, otpRequest.getCodeHash());

        // Log OTP attempt trong transaction mới
        try {
            logOtpAttemptNewTransaction(otpRequest, otpCode, isValid);
            log.debug("OTP attempt logged for {} - Success: {}", identityValue, isValid);
        } catch (Exception e) {
            log.warn("Failed to log OTP attempt for {}: {}", identityValue, e.getMessage());
        }

        if (isValid) {
            otpRequest.setStatus(OtpStatus.VERIFIED);
            otpRequest.setVerifiedAt(ZonedDateTime.now());
            otpRequestRepository.save(otpRequest);
            log.info("OTP verified successfully for {}", identityValue);
            return;
        } else {
            // Revoke nếu đạt max attempts sau lần nhập này
            if (otpRequest.getAttemptCount() >= otpRequest.getMaxAttempts()) {
                otpRequest.setStatus(OtpStatus.REVOKED);
                otpRequest.setRevokedAt(ZonedDateTime.now());
                otpRequestRepository.save(otpRequest);
                log.warn("Max attempts reached. OTP revoked for {}", identityValue);
                throw new OtpException("OTP_MAX_ATTEMPTS", "Bạn đã nhập sai quá nhiều lần. Vui lòng bấm 'Gửi lại mã' để nhận mã mới.");
            } else {
                log.warn("Invalid OTP attempt {} of {} for {}",
                        otpRequest.getAttemptCount(), otpRequest.getMaxAttempts(), identityValue);
                throw new OtpException("OTP_INVALID", "Mã OTP không đúng. Vui lòng thử lại.");
            }
        }
    }

    // Method log OTP attempt riêng, transaction mới
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logOtpAttemptNewTransaction(OtpRequest otpRequest, String otpCode, boolean success) {
        OtpAttempt attempt = OtpAttempt.builder()
                .otpRequest(otpRequest)
                .inputHash(passwordEncoder.encode(otpCode))
                .success(success)
                .attemptedAt(ZonedDateTime.now())
                .build();
        otpAttemptRepository.save(attempt);
    }


    @Override
    @Transactional
    public OtpRequest resendOtp(String identityValue, OtpPurpose purpose) {
        ZonedDateTime now = ZonedDateTime.now();
        
        // 1. Tìm OTP request gần nhất (bất kỳ status nào trừ VERIFIED)
        List<OtpRequest> recentOtps = otpRequestRepository
            .findRecentUnverifiedByIdentityAndPurpose(identityValue, purpose);
        
        OtpRequest latestOtp = recentOtps.isEmpty() ? null : recentOtps.get(0);
        
        // 2. Check cooldown 60 giây từ lần gửi cuối
        if (latestOtp != null && latestOtp.getLastSentAt() != null) {
            ZonedDateTime cooldownEnd = latestOtp.getLastSentAt().plusSeconds(60);
            if (now.isBefore(cooldownEnd)) {
                long secondsRemaining = java.time.Duration.between(now, cooldownEnd).getSeconds();
                log.info("Cooldown active for {} - {} seconds remaining", 
                    identityValue, secondsRemaining);
                throw new OtpException("OTP_COOLDOWN", 
                    String.format("Vui lòng chờ %d giây trước khi gửi lại OTP.", secondsRemaining));
            }
        }
        
        // 3. Rate limit: Max 5 lần gửi (resendCount + 1 lần đầu = tổng 5 lần)
        // Chỉ check nếu OTP còn trong 5 phút gần đây
        if (latestOtp != null) {
            ZonedDateTime fiveMinutesAgo = now.minusMinutes(5);
            boolean isRecent = latestOtp.getLastSentAt() != null 
                ? latestOtp.getLastSentAt().isAfter(fiveMinutesAgo)
                : latestOtp.getCreatedAt().isAfter(fiveMinutesAgo);
            int totalSends = latestOtp.getResendCount() + 1; // +1 cho lần gửi đầu tiên
            
            if (isRecent && totalSends >= 5) {
                log.warn("Rate limit exceeded for {} - {} sends for this OTP session", 
                    identityValue, totalSends);
                throw new OtpException("OTP_RATE_LIMIT", 
                    "Bạn đã gửi OTP quá nhiều lần. Vui lòng thử lại sau 5 phút.");
            }
        }
        
        // 4. Nếu không có OTP hoặc OTP đã hết hạn/revoked → tạo mới
        if (latestOtp == null || 
            latestOtp.getStatus() != OtpStatus.PENDING || 
            latestOtp.isExpired()) {
            
            log.info("Creating new OTP for {} (no valid pending OTP found)", identityValue);
            
            // Kế thừa resendCount từ OTP cũ nếu còn trong 5 phút
            int inheritedResendCount = 0;
            if (latestOtp != null) {
                ZonedDateTime fiveMinutesAgo = now.minusMinutes(5);
                boolean isRecent = latestOtp.getLastSentAt() != null 
                    ? latestOtp.getLastSentAt().isAfter(fiveMinutesAgo)
                    : latestOtp.getCreatedAt().isAfter(fiveMinutesAgo);
                if (isRecent) {
                    inheritedResendCount = latestOtp.getResendCount() + 1; // +1 vì đây là lần gửi mới
                    
                    // ✅ FIX: Check rate limit TRƯỚC khi tạo OTP mới
                    // totalSends = inheritedResendCount + 1 (vì inheritedResendCount đã +1 rồi, đây là lần gửi tiếp theo)
                    int totalSends = inheritedResendCount + 1;
                    if (totalSends > 5) {
                        log.warn("Rate limit exceeded for {} - {} sends in last 5 minutes (expired OTP case)", 
                            identityValue, totalSends);
                        throw new OtpException("OTP_RATE_LIMIT", 
                            "Bạn đã gửi OTP quá nhiều lần. Vui lòng thử lại sau 5 phút.");
                    }
                }
                
                // Revoke OTP cũ nếu còn PENDING
                if (latestOtp.getStatus() == OtpStatus.PENDING) {
                    latestOtp.setStatus(OtpStatus.REVOKED);
                    latestOtp.setRevokedAt(now);
                    otpRequestRepository.save(latestOtp);
                }
            }
            
            return createAndSendNewOtpWithResendCount(identityValue, purpose, now, inheritedResendCount);
        }
        
        // 5. Có pending OTP → cập nhật với mã mới
        int newSendCount = latestOtp.getResendCount() + 1;
        log.info("Resending OTP for {} (sendCount: {}, attemptCount: {})", 
            identityValue, newSendCount + 1, latestOtp.getAttemptCount());
        
        String newOtpCode = generateOtpCode();
        String newHashedCode = passwordEncoder.encode(newOtpCode);
        
        latestOtp.setCodeHash(newHashedCode);
        latestOtp.setCodeHint(newOtpCode.substring(0, 2) + "****");
        latestOtp.setResendCount(newSendCount);
        latestOtp.setLastSentAt(now);
        latestOtp.setExpiresAt(now.plusMinutes(5));
        latestOtp.setAttemptCount(0); // Reset attempt count
        
        try {
            emailService.sendOtpEmail(identityValue, newOtpCode, purpose);
            log.info("OTP resent to {} (total sends: {})", 
                identityValue, newSendCount + 1);
            return otpRequestRepository.save(latestOtp);
        } catch (Exception e) {
            log.error("Failed to resend OTP to {}: {}", identityValue, e.getMessage());
            throw new RuntimeException("Gửi lại OTP thất bại. Vui lòng thử lại.");
        }
    }
    
    /**
     * Helper method để tạo và gửi OTP mới
     */
    private OtpRequest createAndSendNewOtp(String identityValue, OtpPurpose purpose, ZonedDateTime now) {
        return createAndSendNewOtpWithResendCount(identityValue, purpose, now, 0);
    }
    
    /**
     * Helper method để tạo và gửi OTP mới với resendCount kế thừa
     */
    private OtpRequest createAndSendNewOtpWithResendCount(String identityValue, OtpPurpose purpose, 
                                                          ZonedDateTime now, int resendCount) {
        String otpCode = generateOtpCode();
        String hashedCode = passwordEncoder.encode(otpCode);
        
        OtpRequest otpRequest = OtpRequest.builder()
            .identityKind("email")
            .identityValue(identityValue)
            .channel(OtpChannel.EMAIL)
            .purpose(purpose)
            .codeHash(hashedCode)
            .codeLength(6)
            .codeHint(otpCode.substring(0, 2) + "****")
            .status(OtpStatus.PENDING)
            .createdAt(now)
            .expiresAt(now.plusMinutes(5))
            .lastSentAt(now)
            .attemptCount(0)
            .maxAttempts(5)
            .resendCount(resendCount)
            .build();
        
        try {
            emailService.sendOtpEmail(identityValue, otpCode, purpose);
            log.info("New OTP created and sent to {}", identityValue);
            return otpRequestRepository.save(otpRequest);
        } catch (Exception e) {
            log.error("Failed to send new OTP to {}: {}", identityValue, e.getMessage());
            throw new RuntimeException("Gửi OTP thất bại. Vui lòng thử lại.");
        }
    }

    @Override
    public boolean hasPendingOtp(String identityValue, OtpPurpose purpose) {
        List<OtpRequest> otpRequests = otpRequestRepository
            .findByIdentityValueAndPurposeAndStatus(identityValue, purpose, OtpStatus.PENDING);
        return !otpRequests.isEmpty() && !otpRequests.get(0).isExpired();
    }

    @Override
    @Transactional
    public void cleanupExpiredOtps() {
        ZonedDateTime now = ZonedDateTime.now();
        List<OtpRequest> expiredRequests = otpRequestRepository
            .findExpiredRequests(now, OtpStatus.PENDING);

        for (OtpRequest request : expiredRequests) {
            request.setStatus(OtpStatus.EXPIRED);
        }

        if (!expiredRequests.isEmpty()) {
            otpRequestRepository.saveAll(expiredRequests);
            log.info("Expired {} old OTP requests", expiredRequests.size());
        }
    }

    @Override
    @Transactional
    public void revokeAllPendingOtp(String identityValue, OtpPurpose purpose) {
        List<OtpRequest> pendingOtps = otpRequestRepository
            .findByIdentityValueAndPurposeAndStatus(identityValue, purpose, OtpStatus.PENDING);

        if (!pendingOtps.isEmpty()) {
            pendingOtps.forEach(otp -> {
                otp.setStatus(OtpStatus.REVOKED);
                otp.setRevokedAt(ZonedDateTime.now());
            });
            otpRequestRepository.saveAll(pendingOtps);
            log.info("Revoked {} pending OTPs for {} with purpose {}", 
                pendingOtps.size(), identityValue, purpose);
        }
    }

    private String generateOtpCode() {
        SecureRandom random = new SecureRandom();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }
}