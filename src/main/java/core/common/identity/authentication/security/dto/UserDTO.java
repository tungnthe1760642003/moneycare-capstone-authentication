package core.common.identity.authentication.security.dto;


import lombok.*;


import java.util.Set;
import java.util.UUID;


@Setter
@Getter
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDTO {
    private UUID id;
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private Set<RoleDTO> roles;

}