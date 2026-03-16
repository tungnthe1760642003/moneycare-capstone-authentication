package core.common.identity.authentication.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v3")
public class OpenApiYamlController {

    @Autowired
    private OpenAPI openAPI;

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    @GetMapping(value = "/api-docs.yaml", produces = "application/yaml")
    public String getYaml() throws Exception {
        return yamlMapper.writeValueAsString(openAPI);
    }
}
