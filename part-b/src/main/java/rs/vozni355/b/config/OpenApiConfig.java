package rs.vozni355.b.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI vozniParkOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Vozni park API - Part B")
                .version("1.0.0")
                .description("Index 355/2026. Same REST contract as Part A (JDBC + Jersey)."));
    }
}
