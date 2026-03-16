package core.common.identity.authentication.security.dto;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import core.common.identity.authentication.security.dto.RoleDTO;
import lombok.*;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AuthenticatedUserDto {

    private UUID id;
	private String name;

	private String firstname;

	private String lastname;

	private String email;

	private String username;

	private String password;


    @Builder.Default
    private Set<RoleDTO> roles = new HashSet<>();


}
