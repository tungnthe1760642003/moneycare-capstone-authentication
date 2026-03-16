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
@Table(name = "auth_identities")
public class AuthIdentity {


   @Id
   @GeneratedValue(strategy = GenerationType.UUID)
   private UUID id;


   @ManyToOne(fetch = FetchType.LAZY, optional = false)
   @JoinColumn(name = "user_id", nullable = false)
   private User user;


   /**
    * Provider map sang Postgres enum (auth_provider).
    * Dùng NAMED_ENUM để Hibernate bind param chuẩn type, tránh lỗi operator.
    */
   @Enumerated(EnumType.STRING)
   @Column(nullable = false, columnDefinition = "auth_provider")
   @JdbcTypeCode(SqlTypes.NAMED_ENUM) // <--- quan trọng
   private Provider provider;


   @Column(name = "provider_subject")
   private String providerSubject;


   @Column(name = "email_at_provider")
   private String emailAtProvider;


   @Column(name = "raw_profile", columnDefinition = "jsonb")
   @JdbcTypeCode(SqlTypes.JSON)
   private String rawProfile;


   @Column(columnDefinition = "TEXT")
   private String refreshTokenEnc;


   @Column(name = "access_token_exp_at")
   private OffsetDateTime accessTokenExpAt;


   @Column(name = "last_signin_at")
   private OffsetDateTime lastSigninAt;


   @Column(name = "created_at", nullable = false, updatable = false)
   private OffsetDateTime createdAt;


   @PrePersist
   public void prePersist() {
       if (createdAt == null) createdAt = OffsetDateTime.now();
   }
}



