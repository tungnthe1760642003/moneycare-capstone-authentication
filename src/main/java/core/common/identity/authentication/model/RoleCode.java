package core.common.identity.authentication.model;


public enum RoleCode {
   ADMIN("admin"),
   USER("user");


   private final String code;


   RoleCode(String code) {
       this.code = code;
   }


   public String getCode() {
       return code;
   }

   public static RoleCode fromCode(String code) {
       for (RoleCode role : RoleCode.values()) {
           if (role.code.equalsIgnoreCase(code)) {
               return role;
           }
       }
       throw new IllegalArgumentException("Unknown role: " + code);
   }
}



