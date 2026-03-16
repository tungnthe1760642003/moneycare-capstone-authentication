package core.common.identity.authentication.configuration.configApp;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabasePropertySourceInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment env = context.getEnvironment();

        // Tạo datasource thủ công vì lúc này Spring chưa inject tự động được
        DataSource ds = buildDataSource(env);
        JdbcTemplate jdbcTemplate = new JdbcTemplate(ds);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList("SELECT config_key, config_value FROM app_config");

        Map<String, Object> props = new HashMap<>();
        for (Map<String, Object> row : rows) {
            props.put((String) row.get("config_key"), row.get("config_value"));
        }

        PropertySource<?> propertySource = new DatabasePropertySource("dbConfig", props);
        env.getPropertySources().addFirst(propertySource);
    }

    private DataSource buildDataSource(ConfigurableEnvironment env) {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("org.postgresql.Driver");
        ds.setUrl(env.getProperty("spring.datasource.url"));
        ds.setUsername(env.getProperty("spring.datasource.username"));
        ds.setPassword(env.getProperty("spring.datasource.password"));
        return ds;
    }
}