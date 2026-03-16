package core.common.identity.authentication.repository;

import core.common.identity.authentication.model.PasswordCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PasswordCredentialRepository extends JpaRepository<PasswordCredential, UUID> {

    // Có password local nếu tồn tại bản ghi PasswordCredential cho user có email này
    @Query("""
        select (count(pc) > 0)
          from PasswordCredential pc
          join pc.user u
          join u.emails e
         where lower(e.email) = lower(:email)
        """)
    boolean existsLocalPasswordByEmail(@Param("email") String email);
}