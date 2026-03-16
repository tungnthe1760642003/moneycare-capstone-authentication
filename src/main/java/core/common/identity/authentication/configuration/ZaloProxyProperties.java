package core.common.identity.authentication.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "zalo.proxy")
public class ZaloProxyProperties {
    private String host;
    private int port;
    
    public boolean isEnabled() {
        return host != null && !host.isBlank() && port > 0;
    }
}
