package core.common.identity.authentication.model;

import jakarta.persistence.Embeddable;
import lombok.*;


import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class UserRoleId implements Serializable {


   private UUID userId;
   private Long roleId;


   @Override
   public boolean equals(Object o) {
       if (this == o) return true;
       if (!(o instanceof UserRoleId that)) return false;
       return Objects.equals(userId, that.userId) &&
               Objects.equals(roleId, that.roleId);
   }


   @Override
   public int hashCode() {
       return Objects.hash(userId, roleId);
   }
}
