package com.bexai.stockmulti.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación Swagger (OpenAPI) del backend.
 *
 * - Swagger UI: /swagger-ui.html (página para probar los endpoints desde el navegador)
 * - JSON de la especificación: /v3/api-docs
 *
 * Se declara el esquema "bearerAuth" (JWT): en Swagger UI el botón "Authorize" pide el token
 * que devuelve POST /api/auth/login y lo envía en el header Authorization de cada prueba.
 * Estas rutas están fuera de /api/**, así que el AuthInterceptor no las bloquea.
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("StockMulti API")
                        .version("1.0")
                        .description("Backend de inventario multi-tienda. Primero usa POST /api/auth/login, "
                                + "copia el token y pégalo en el botón Authorize."))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
