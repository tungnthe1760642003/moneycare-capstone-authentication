package core.common.identity.authentication.security.mapper;


import core.common.identity.authentication.model.User;
import core.common.identity.authentication.model.UserRole;
import core.common.identity.authentication.security.dto.AuthenticatedUserDto;
import core.common.identity.authentication.security.dto.RegistrationRequest;
import core.common.identity.authentication.security.dto.RoleDTO;
import core.common.identity.authentication.security.dto.UserDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;


import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {


    UserMapper INSTANCE = Mappers.getMapper(UserMapper.class);


    UserDTO toDto(User user, Set<RoleDTO> roles);


    User convertToUser(RegistrationRequest registrationRequest);


    @Mapping(target = "roles", expression = "java(mapRoles(user))")
    @Mapping(target = "password", source = "passwordCredential.passwordHash")
    @Mapping(target = "email", expression = "java(user.getPrimaryEmail())")
    AuthenticatedUserDto convertToAuthenticatedUserDto(User user);


    User convertToUser(AuthenticatedUserDto authenticatedUserDto);


    default Set<RoleDTO> mapRoles(User user) {
        if (user == null || user.getUserRoles() == null) {
            return Collections.emptySet();
        }
        return user.getUserRoles().stream()
                .map(ur -> new RoleDTO(
                        ur.getRole().getId(),
                        ur.getRole().getCode(),
                        ur.getRole().getName()
                ))
                .collect(Collectors.toSet());
    }
}

