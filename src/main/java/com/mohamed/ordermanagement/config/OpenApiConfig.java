package com.mohamed.ordermanagement.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI orderManagementOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Order Management API")
                        .version("v1")
                        .description("""
                                Modular monolith for user accounts, product catalogue and orders.

                                Public endpoints: signup, login, product catalogue.
                                Protected endpoints: current user profile and orders.
                                Product writes require an ADMIN account.

                                Use POST /signup to create an account, then POST /login,
                                and paste the returned access token with Authorize.
                                """))
                .components(new Components()
                        .addSecuritySchemes(
                                BEARER_SCHEME,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("JWT access token returned by the login endpoint")
                        ));
    }
}
