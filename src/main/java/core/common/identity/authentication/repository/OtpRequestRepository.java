package core.common.identity.authentication.repository;

import core.common.identity.authentication.model.OtpRequest;
import core.common.identity.authentication.model.OtpPurpose;
import core.common.identity.authentication.model.OtpStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for OtpRequest entity
 *
 * @author Duc
 */
@Repository
public interface OtpRequestRepository extends JpaRepository<OtpRequest, UUID> {

    /**
     * Find pending OTP request by identity value and purpose
     */
    @Query("SELECT o FROM OtpRequest o WHERE o.identityValue = :identityValue " +
           "AND o.purpose = :purpose AND o.status = :status " +
           "ORDER BY o.createdAt DESC")
    List<OtpRequest> findByIdentityValueAndPurposeAndStatus(
            @Param("identityValue") String identityValue,
            @Param("purpose") OtpPurpose purpose,
            @Param("status") OtpStatus status
    );

    /**
     * Find latest OTP request by identity value and purpose
     */
    @Query("SELECT o FROM OtpRequest o WHERE o.identityValue = :identityValue " +
           "AND o.purpose = :purpose ORDER BY o.createdAt DESC")
    Optional<OtpRequest> findLatestByIdentityValueAndPurpose(
            @Param("identityValue") String identityValue,
            @Param("purpose") OtpPurpose purpose
    );

    /**
     * Find all OTP requests by identity value and purpose (any status)
     */
    @Query("SELECT o FROM OtpRequest o WHERE o.identityValue = :identityValue " +
           "AND o.purpose = :purpose ORDER BY o.createdAt DESC")
    List<OtpRequest> findAllByIdentityValueAndPurpose(
            @Param("identityValue") String identityValue,
            @Param("purpose") OtpPurpose purpose
    );

    /**
     * Find all expired OTP requests
     */
    @Query("SELECT o FROM OtpRequest o WHERE o.expiresAt < :now AND o.status = :status")
    List<OtpRequest> findExpiredRequests(
            @Param("now") ZonedDateTime now,
            @Param("status") OtpStatus status
    );

    /**
     * Count pending requests for an identity within timeframe
     */
    @Query("SELECT COUNT(o) FROM OtpRequest o WHERE o.identityValue = :identityValue " +
           "AND o.purpose = :purpose AND o.status = :status " +
           "AND o.createdAt > :since")
    long countPendingRequestsSince(
            @Param("identityValue") String identityValue,
            @Param("purpose") OtpPurpose purpose,
            @Param("status") OtpStatus status,
            @Param("since") ZonedDateTime since
    );

    /**
     * Count OTP requests sent within timeframe (for rate limiting)
     * Counts based on lastSentAt or createdAt
     */
    @Query("SELECT COUNT(o) FROM OtpRequest o WHERE o.identityValue = :identityValue " +
           "AND o.purpose = :purpose " +
           "AND COALESCE(o.lastSentAt, o.createdAt) > :since")
    long countRequestsSentSince(
            @Param("identityValue") String identityValue,
            @Param("purpose") OtpPurpose purpose,
            @Param("since") ZonedDateTime since
    );

    /**
     * Find recent unverified OTP requests (PENDING, EXPIRED, REVOKED - not VERIFIED)
     */
    @Query("SELECT o FROM OtpRequest o WHERE o.identityValue = :identityValue " +
           "AND o.purpose = :purpose AND o.status != 'VERIFIED' " +
           "ORDER BY o.createdAt DESC")
    List<OtpRequest> findRecentUnverifiedByIdentityAndPurpose(
            @Param("identityValue") String identityValue,
            @Param("purpose") OtpPurpose purpose
    );
}