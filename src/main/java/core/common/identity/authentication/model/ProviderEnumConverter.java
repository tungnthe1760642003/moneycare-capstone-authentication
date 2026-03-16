package core.common.identity.authentication.model;


import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;


@Converter(autoApply = true)
public class ProviderEnumConverter implements AttributeConverter<Provider, String> {


   @Override
   public String convertToDatabaseColumn(Provider attribute) {
       if (attribute == null) return null;
       // Hibernate sẽ convert sang text (vd: "google")
       return attribute.name();
   }


   @Override
   public Provider convertToEntityAttribute(String dbData) {
       if (dbData == null) return null;
       try {
           return Provider.valueOf(dbData);
       } catch (IllegalArgumentException ex) {
           throw new RuntimeException("Unknown provider enum value from DB: " + dbData, ex);
       }
   }
}



