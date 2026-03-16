package core.common.identity.authentication.service;

import core.common.identity.authentication.model.OtpRequest;
import core.common.identity.authentication.model.OtpPurpose;

/**
 * Service interface for OTP operations
 *
 * @author Duc
 */
public interface OtpService {

    OtpRequest generateAndSendOtp(String identityValue, String identityKind, String channel, OtpPurpose purpose);

    void verifyOtp(String identityValue, OtpPurpose purpose, String otpCode);

    boolean hasPendingOtp(String identityValue, OtpPurpose purpose);

    OtpRequest resendOtp(String identityValue, OtpPurpose purpose);

    void revokeAllPendingOtp(String identityValue, OtpPurpose purpose);

    void cleanupExpiredOtps();
}