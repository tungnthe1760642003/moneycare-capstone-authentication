package core.common.identity.authentication.repository;

import core.common.identity.authentication.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
public interface RoleRepository extends JpaRepository<Role, Long> {
	
	Role findByCode(String code);
}
