package core.common.identity.authentication.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.ZonedDateTime;

/**
 * Entity representing OTP verification attempts
 *
 * @author Duc
 */
@Entity
@Table(name = "otp_attempts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class OtpAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    private OtpRequest otpRequest; // This references otp_verifications.id

    @Column(name = "input_hash", nullable = false)
    private String inputHash;

    @Column(name = "success", nullable = false)
    private Boolean success;

    @Builder.Default
    @Column(name = "attempted_at", nullable = false)
    private ZonedDateTime attemptedAt = ZonedDateTime.now();
}