package org.handel.incheki.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springdoc.core.customizers.OpenApiCustomizer;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI inchekyOpenAPI() {
        return new OpenAPI( )
                .info( new Info( )
                        .title("API REST - Incheky")
                        .version("1.0.0")
                        .description("Documentación de los servicios REST para la administración de Incheky.")
                        .contact( new Contact( )
                                .name("Equipo de Desarrollo")
                        )
                ). components(new Components()
                .addSecuritySchemes("SessionCookie",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID")
                                .description("Cookie de sesión HTTP utilizada para autenticar al usuario.")
                )
        );
    }

    /**
     * Documenta la autenticación por sesión sin asumir que todos los endpoints
     * requieren iniciar sesión. Los endpoints públicos se representan con una
     * Security Requirement Object vacío; los endpoints que validan HttpSession
     * requieren la cookie JSESSIONID.
     */
    @Bean
    public OpenApiCustomizer sessionSecurityDocumentation() {
        return openApi -> {
            openApi.getPaths().forEach((path, pathItem) ->
                    pathItem.readOperations().forEach(operation ->
                            operation.setSecurity(List.of(new SecurityRequirement()))
                    )
            );

            requireSession(openApi, "/api/auth/logout", io.swagger.v3.oas.models.PathItem.HttpMethod.POST);
            requireSession(openApi, "/api/auth/me", io.swagger.v3.oas.models.PathItem.HttpMethod.GET);
            requireSession(openApi, "/api/auth/me", io.swagger.v3.oas.models.PathItem.HttpMethod.PUT);
            requireSession(openApi, "/api/usuarios/{id}/estado", io.swagger.v3.oas.models.PathItem.HttpMethod.PATCH);
            requireSession(openApi, "/api/ventas/mis-compras", io.swagger.v3.oas.models.PathItem.HttpMethod.GET);
            requireSession(openApi, "/api/ventas", io.swagger.v3.oas.models.PathItem.HttpMethod.POST);
            requireSession(openApi, "/api/ventas/{id}/ticket", io.swagger.v3.oas.models.PathItem.HttpMethod.GET);
        };
    }

    private void requireSession(
            OpenAPI openApi,
            String path,
            io.swagger.v3.oas.models.PathItem.HttpMethod method) {
        if (openApi.getPaths() != null && openApi.getPaths().get(path) != null) {
            var operation = openApi.getPaths().get(path).readOperationsMap().get(method);
            if (operation != null) {
                operation.setSecurity(List.of(new SecurityRequirement().addList("SessionCookie")));
            }
        }
    }
}
