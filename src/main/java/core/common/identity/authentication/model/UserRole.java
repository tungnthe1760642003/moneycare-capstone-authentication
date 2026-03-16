package core.common.identity.authentication.model;


import jakarta.persistence.*;
import lombok.*;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
       name = "user_roles",
       uniqueConstraints = {
               @UniqueConstraint(columnNames = {"user_id", "role_id"})
       }
)
public class UserRole {


   @EmbeddedId
   private UserRoleId id = new UserRoleId();


   @ManyToOne(fetch = FetchType.LAZY)
   @MapsId("userId")
   @JoinColumn(name = "user_id", nullable = false)
   private User user;


   @ManyToOne(fetch = FetchType.LAZY)
   @MapsId("roleId")
   @JoinColumn(name = "role_id", nullable = false)
   private Role role;
}



