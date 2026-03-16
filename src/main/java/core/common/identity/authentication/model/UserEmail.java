package core.common.identity.authentication.model;



import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "user_emails",
        uniqueConstraints = {
                @UniqueConstraint(name = "user_emails_pkey", columnNames = {"id"})
        },
        indexes = {
                @Index(name = "uq_user_emails_primary", columnList = "user_id")
        }
)
public class UserEmail {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "is_primary", nullable = false)
    private Boolean isPrimary;

    @Column(name = "is_verified", nullable = false)
    private Boolean isVerified;

    @Column(name = "verified_at")
    private OffsetDateTime verifiedAt;

    @Column(name = "created_at", updatable = false, nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }

    /** Domain helper: đánh dấu email đã verify */
    public void markVerified() {
        this.isVerified = true;
        this.verifiedAt = OffsetDateTime.now();
    }
}
