package core.common.identity.authentication.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "otp_requests")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class OtpRequest {

    @Id
    @UuidGenerator
    @Column(name = "id", columnDefinition = "UUID")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "identity_kind", nullable = false)
    private String identityKind;

    @Column(name = "identity_value", nullable = false)
    private String identityValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_email_id")
    private UserEmail userEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 50)
    private OtpChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 50)
    private OtpPurpose purpose;

    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Column(name = "code_length", nullable = false)
    private Integer codeLength;

    @Column(name = "code_hint")
    private String codeHint;

    @Builder.Default
    @Column(name = "resend_count", nullable = false)
    private Integer resendCount = 0;

    @Builder.Default
    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount = 0;

    @Builder.Default
    @Column(name = "max_attempts", nullable = false)
    private Integer maxAttempts = 5;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private OtpStatus status = OtpStatus.PENDING;

    @Builder.Default
    @Column(name = "created_at", nullable = false)
    private ZonedDateTime createdAt = ZonedDateTime.now();

    @Column(name = "expires_at", nullable = false)
    private ZonedDateTime expiresAt;

    @Column(name = "verified_at")
    private ZonedDateTime verifiedAt;

    @Column(name = "revoked_at")
    private ZonedDateTime revokedAt;

    @Column(name = "last_attempt_at")
    private ZonedDateTime lastAttemptAt;

    @Column(name = "last_sent_at")
    private ZonedDateTime lastSentAt;

    @Builder.Default
    @OneToMany(mappedBy = "otpRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OtpAttempt> attempts = new ArrayList<>();

    public boolean isExpired() {
        return ZonedDateTime.now().isAfter(expiresAt);
    }

    public boolean isMaxAttemptsReached() {
        return attemptCount >= maxAttempts;
    }

    public boolean canBeVerified() {
        return OtpStatus.PENDING.equals(status) && 
               !isExpired() && 
               !isMaxAttemptsReached();
    }
}