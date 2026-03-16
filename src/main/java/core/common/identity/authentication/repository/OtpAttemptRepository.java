package core.common.identity.authentication.repository;

import core.common.identity.authentication.model.OtpAttempt;
import core.common.identity.authentication.model.OtpRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;

/**
 * Repository interface for OtpAttempt entity
 *
 * @author Duc
 */
@Repository
public interface OtpAttemptRepository extends JpaRepository<OtpAttempt, Long> {

    /**
     * Find all attempts for an OTP request
     */
    List<OtpAttempt> findByOtpRequestOrderByAttemptedAtDesc(OtpRequest otpRequest);

    /**
     * Count failed attempts for an OTP request
     */
    long countByOtpRequestAndSuccessFalse(OtpRequest otpRequest);

    /**
     * Count attempts within a timeframe for an OTP request
     */
    @Query("SELECT COUNT(a) FROM OtpAttempt a WHERE a.otpRequest = :otpRequest " +
           "AND a.attemptedAt > :since")
    long countAttemptsSince(
            @Param("otpRequest") OtpRequest otpRequest,
            @Param("since") ZonedDateTime since
    );
}