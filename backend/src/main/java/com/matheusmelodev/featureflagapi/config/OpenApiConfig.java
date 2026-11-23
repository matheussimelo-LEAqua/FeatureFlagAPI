package com.matheusmelodev.featureflagapi.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI featureFlagOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Feature Flag API")
                .description("API REST para gerenciamento, rollout progressivo e avaliação de feature flags.")
                .version("1.0.0")
                .contact(new Contact().name("Feature Flag API").email("contato@featureflag.local")));
    }
}
