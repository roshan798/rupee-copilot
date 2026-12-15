package com.roshan798.rupee_copilot.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI rupeeCopilotOpenAPI() {
        final String cookieSchemeName = "cookieAuth";
        final String bearerSchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("RupeeCopilot API")
                        .description("Personal Finance Tracker & AI Copilot REST API")
                        .version("v1"))
                .addSecurityItem(new SecurityRequirement()
                        .addList(cookieSchemeName)
                        .addList(bearerSchemeName))
                .components(new Components()
                        .addSecuritySchemes(cookieSchemeName, new SecurityScheme()
                                .name("access_token")
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE))
                        .addSecuritySchemes(bearerSchemeName, new SecurityScheme()
                                .name(bearerSchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}