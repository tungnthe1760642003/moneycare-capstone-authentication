package core.common.identity.authentication.model;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;
@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "password_credentials")
public class PasswordCredential {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "password_version", nullable = false)
    private Integer passwordVersion = 1;

    @Column(name = "password_updated_at", nullable = false)
    private OffsetDateTime passwordUpdatedAt;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = false;

    @PrePersist
    @PreUpdate
    void timestamps() {
        if (passwordUpdatedAt == null) passwordUpdatedAt = OffsetDateTime.now();
    }

    /* Domain helpers <=> Update Password */
    public void rotatePassword(String newHash, Integer version, boolean mustChange) {
        this.passwordHash = newHash;
        if (version != null) this.passwordVersion = version;
        this.passwordUpdatedAt = OffsetDateTime.now();
        this.mustChangePassword = mustChange;
    }

    public void requireChangeOnNextLogin() {
        this.mustChangePassword = true;
    }

    public void clearRequireChange() {
        this.mustChangePassword = false;
    }
}
