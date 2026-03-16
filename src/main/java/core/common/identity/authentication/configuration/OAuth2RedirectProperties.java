package core.common.identity.authentication.configuration;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "oauth2.redirect")
public class OAuth2RedirectProperties {
    
    /**
     * Base URL của frontend (ví dụ: http://localhost:3000)
     */
    private String baseUrl;
    
    /**
     * Path redirect khi login thành công (ví dụ: /dashboard)
     */
    private String successPath;
    
    /**
     * Path redirect khi login thất bại (ví dụ: /sign-in)
     */
    private String failurePath;
    
    /**
     * Tạo URL redirect đầy đủ với locale
     * @param locale ngôn ngữ (vi/en)
     * @param path đường dẫn
     * @return URL đầy đủ
     */
    public String buildRedirectUrl(String locale, String path) {
        return String.format("%s/%s%s", baseUrl, locale, path);
    }
}
