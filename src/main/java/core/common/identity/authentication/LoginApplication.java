package core.common.identity.authentication;

import core.common.identity.authentication.configuration.configApp.DatabasePropertySourceInitializer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class LoginApplication {
    public static void main(String[] args) {
     
        SpringApplication app = new SpringApplication(LoginApplication.class);
        app.addInitializers(new DatabasePropertySourceInitializer());
        app.run(args);
    }
}