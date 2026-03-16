package core.common.identity.authentication.repository;


import core.common.identity.authentication.model.AuthIdentity;
import core.common.identity.authentication.model.Provider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;


import java.util.Optional;
import java.util.UUID;


@Repository
public interface AuthIdentityRepository extends JpaRepository<AuthIdentity, UUID> {


    Optional<AuthIdentity> findByProviderAndProviderSubject(Provider provider, String providerSubject);

    @Query("""
      select ai.user.id
      from AuthIdentity ai
      where ai.provider = :provider and ai.providerSubject = :subject
    """)
    Optional<UUID> findUserIdByProviderAndProviderSubject(Provider provider, String subject);
}