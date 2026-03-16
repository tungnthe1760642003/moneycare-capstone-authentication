package core.common.identity.authentication.repository;

import core.common.identity.authentication.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */

public interface UserRepository extends JpaRepository<User, UUID> {

//	User findByEmail(String email);
//
//	User findByUsername(String username);
//
//	boolean existsByEmail(String email);
//
//	boolean existsByUsername(String username);


    // ---- Tìm user theo username (load luôn roles + passwordCredential + emails) ----
    @EntityGraph(attributePaths = {"userRoles.role", "passwordCredential", "emails"})
    Optional<User> findByUsername(String username);

    // ---- Tìm user theo email trong UserEmail ----
    @EntityGraph(attributePaths = {"userRoles.role", "passwordCredential", "emails"})
    @Query("""
        SELECT u FROM User u
        LEFT JOIN FETCH u.userRoles ur
        LEFT JOIN FETCH ur.role
        WHERE EXISTS (
            SELECT 1 FROM UserEmail e WHERE e.user = u AND e.email = :email
        )
    """)
    Optional<User> findByEmailsEmail(@Param("email") String email);

    // ---- Check tồn tại email ----
    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END " +
            "FROM UserEmail e WHERE e.email = :email")
    boolean existsByEmail(@Param("email") String email);

    // ---- Check tồn tại username ----
    boolean existsByUsername(String username);


    @Query("""
      select u from User u
      left join fetch u.userRoles ur
      left join fetch ur.role
      where u.id = :id
    """)
    Optional<User> findByIdWithRoles(UUID id);

}
