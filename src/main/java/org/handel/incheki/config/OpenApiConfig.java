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
                                        .description("Autenticación de compatibilidad mediante sesión HTTP mientras se coordinan los clientes.")
                )
                .addSecuritySchemes("BearerJWT",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Access token JWT de corta duración.")
                )
                .addSecuritySchemes("RefreshCookie",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("incheky_refresh")
                                .description("Refresh token opaco protegido por cookie HttpOnly; se usa junto con protección CSRF.")
                )
                .addSecuritySchemes("CsrfHeader",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-XSRF-TOKEN")
                                .description("Valor de la cookie XSRF-TOKEN que debe enviarse en la cabecera para solicitudes con cookies.")
                )
        );
    }

    /**
     * Documenta el bearer JWT y la sesión de compatibilidad sin asumir que todos
     * los endpoints requieren iniciar sesión.
     */
    @Bean
    public OpenApiCustomizer sessionSecurityDocumentation() {
        return openApi -> {
            openApi.getPaths().forEach((path, pathItem) ->
                    pathItem.readOperationsMap().forEach((method, operation) -> {
                        if (isPublicAuthPath(path) || "/api/webhooks/stripe".equals(path)) {
                            operation.setSecurity(List.of(new SecurityRequirement()));
                        } else if (path.startsWith("/api/")) {
                            operation.setSecurity(List.of(
                                    new SecurityRequirement().addList("BearerJWT"),
                                    new SecurityRequirement().addList("SessionCookie")
                            ));
                        } else {
                            operation.setSecurity(List.of(new SecurityRequirement()));
                        }
                    })
            );

            requireSession(openApi, "/api/auth/logout", io.swagger.v3.oas.models.PathItem.HttpMethod.POST);
            requireSession(openApi, "/api/auth/me", io.swagger.v3.oas.models.PathItem.HttpMethod.GET);
            requireSession(openApi, "/api/auth/me", io.swagger.v3.oas.models.PathItem.HttpMethod.PUT);
            requireSession(openApi, "/api/usuarios/{id}/estado", io.swagger.v3.oas.models.PathItem.HttpMethod.PATCH);
            requireSession(openApi, "/api/ventas/mis-compras", io.swagger.v3.oas.models.PathItem.HttpMethod.GET);
            requireSession(openApi, "/api/ventas", io.swagger.v3.oas.models.PathItem.HttpMethod.POST);
            requireSession(openApi, "/api/ventas/{id}/ticket", io.swagger.v3.oas.models.PathItem.HttpMethod.GET);
            requireBearer(openApi, "/api/auth/refresh", io.swagger.v3.oas.models.PathItem.HttpMethod.POST);
        };
    }

    private boolean isPublicAuthPath(String path) {
        return "/api/auth/login".equals(path)
                || "/api/auth/login/nfc".equals(path)
                || "/api/auth/register".equals(path)
                || "/api/auth/verify-email".equals(path)
                || "/api/auth/verify-email/resend".equals(path)
                || "/api/auth/password-reset/request".equals(path)
                || "/api/auth/password-reset/confirm".equals(path)
                || "/api/auth/csrf".equals(path)
                || "/api/auth/refresh".equals(path);
    }

    private void requireSession(
            OpenAPI openApi,
            String path,
            io.swagger.v3.oas.models.PathItem.HttpMethod method) {
        if (openApi.getPaths() != null && openApi.getPaths().get(path) != null) {
            var operation = openApi.getPaths().get(path).readOperationsMap().get(method);
            if (operation != null) {
                operation.setSecurity(List.of(
                        new SecurityRequirement().addList("BearerJWT"),
                        new SecurityRequirement().addList("SessionCookie")
                ));
            }
        }
    }

    private void requireBearer(
            OpenAPI openApi,
            String path,
            io.swagger.v3.oas.models.PathItem.HttpMethod method) {
        if (openApi.getPaths() != null && openApi.getPaths().get(path) != null) {
            var operation = openApi.getPaths().get(path).readOperationsMap().get(method);
            if (operation != null) {
                operation.setSecurity(List.of(
                        new SecurityRequirement()
                                .addList("RefreshCookie")
                                .addList("CsrfHeader")
                ));
            }
        }
    }
}
