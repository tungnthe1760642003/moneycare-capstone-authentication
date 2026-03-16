






package core.common.identity.authentication.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.Set;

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
@Table(name = "roles",
	uniqueConstraints = {
		@UniqueConstraint(name = "roles_code_key", columnNames = {"code"})
	}
)
public class Role {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "code", nullable = false, unique = true)
	private String code;

	@Column(name = "name", nullable = false)
	private String name;

	@OneToMany(mappedBy = "role")
	private Set<UserRole> userRoles;

}
