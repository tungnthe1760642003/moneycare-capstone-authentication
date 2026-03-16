package core.common.identity.authentication.security.dto;

import lombok.*;
import org.springframework.web.bind.annotation.ResponseStatus;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RoleDTO {
    private Long id;
    private String code;
    private String name;
}
