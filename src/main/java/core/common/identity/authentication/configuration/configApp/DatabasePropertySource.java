package core.common.identity.authentication.configuration.configApp;

import org.springframework.core.env.PropertySource;

import java.util.Map;

public class DatabasePropertySource extends PropertySource<Object> {

    private final Map<String, Object> properties;

    public DatabasePropertySource(String name, Map<String, Object> properties) {
        super(name);
        this.properties = properties;
    }

    @Override
    public Object getProperty(String name) {
        return properties.get(name);
    }
}
