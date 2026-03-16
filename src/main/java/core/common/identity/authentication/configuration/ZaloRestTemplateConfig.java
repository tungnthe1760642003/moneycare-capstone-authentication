package core.common.identity.authentication.configuration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.net.InetSocketAddress;
import java.net.Proxy;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ZaloRestTemplateConfig {

    private final ZaloProxyProperties proxyProperties;

    @Bean("zaloRestTemplate")
    public RestTemplate zaloRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(10000);

        if (proxyProperties.isEnabled()) {
            Proxy proxy = new Proxy(
                    Proxy.Type.HTTP,
                    new InetSocketAddress(proxyProperties.getHost(), proxyProperties.getPort())
            );
            factory.setProxy(proxy);
            log.info("Zalo RestTemplate configured with proxy: {}:{}", 
                    proxyProperties.getHost(), proxyProperties.getPort());
        } else {
            log.info("Zalo RestTemplate configured without proxy");
        }

        return new RestTemplate(factory);
    }
}
