package org.handel.incheki.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtProperties jwtProperties;
    private final UsuarioRepository usuarioRepository;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .ignoringRequestMatchers(
                    "/api/auth/login",
                    "/api/auth/login/nfc",
                    "/api/auth/register",
                    "/api/auth/logout",
                    "/api/webhooks/stripe"
                ))
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, authException) ->
                    writeError(response, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión"))
                .accessDeniedHandler((request, response, accessDeniedException) ->
                    writeError(response, HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta operación")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/auth/login",
                    "/api/auth/login/nfc",
                    "/api/auth/register",
                    "/api/auth/verify-email",
                    "/api/auth/verify-email/resend",
                    "/api/auth/password-reset/request",
                    "/api/auth/password-reset/confirm",
                    "/api/auth/refresh",
                    "/api/auth/csrf",
                    "/api/webhooks/stripe",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/uploads/**"
                ).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/gastos/**", "/api/reportes/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/api/gastos/**", "/api/reportes/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/api/administradores/**", "/api/cajeros/**", "/api/usuarios/**")
                    .hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/promociones/**")
                    .hasAnyRole("ADMINISTRADOR", "CAJERO")
                .requestMatchers("/api/promociones/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/cajeros/tarjeta-nfc").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/ventas/mis-compras").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/ventas/*/ticket")
                    .hasAnyRole("CLIENTE", "ADMINISTRADOR", "CAJERO")
                .requestMatchers(HttpMethod.GET, "/api/ventas/**")
                    .hasAnyRole("ADMINISTRADOR", "CAJERO")
                .requestMatchers(HttpMethod.POST, "/api/ventas").hasAnyRole("ADMINISTRADOR", "CAJERO")
                .requestMatchers("/api/ventas/**").hasAnyRole("ADMINISTRADOR", "CAJERO")
                .requestMatchers("/api/carrito/**", "/api/pedidos/**").hasRole("CLIENTE")
                .requestMatchers("/api/pagos/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/productos/catalogo")
                    .hasAnyRole("CLIENTE", "ADMINISTRADOR", "CAJERO")
                .requestMatchers(HttpMethod.GET,
                    "/api/clientes/**",
                    "/api/proveedores/**",
                    "/api/productos/**",
                    "/api/abastecimientos/**",
                    "/api/detalle-abastecimientos/**",
                    "/api/detalle-ventas/**")
                    .hasAnyRole("ADMINISTRADOR", "CAJERO")
                .requestMatchers(HttpMethod.POST, "/api/clientes/**",
                    "/api/proveedores/**",
                    "/api/productos/**",
                    "/api/abastecimientos/**",
                    "/api/detalle-abastecimientos/**",
                    "/api/detalle-ventas/**")
                    .hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.PUT, "/api/clientes/**",
                    "/api/proveedores/**",
                    "/api/productos/**",
                    "/api/abastecimientos/**",
                    "/api/detalle-abastecimientos/**",
                    "/api/detalle-ventas/**")
                    .hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.PATCH, "/api/clientes/**",
                    "/api/proveedores/**",
                    "/api/productos/**",
                    "/api/abastecimientos/**",
                    "/api/detalle-abastecimientos/**",
                    "/api/detalle-ventas/**")
                    .hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.DELETE, "/api/clientes/**",
                    "/api/proveedores/**",
                    "/api/productos/**",
                    "/api/abastecimientos/**",
                    "/api/detalle-abastecimientos/**",
                    "/api/detalle-ventas/**")
                    .hasRole("ADMINISTRADOR")
                .requestMatchers("/api/emails/**").hasAnyRole("ADMINISTRADOR", "CAJERO")
                .requestMatchers("/api/auth/me", "/api/auth/logout")
                    .hasAnyRole("CLIENTE", "CAJERO", "ADMINISTRADOR")
                .requestMatchers("/api/**").authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        http.addFilterBefore(
            new LegacySessionAuthenticationFilter(usuarioRepository),
            UsernamePasswordAuthenticationFilter.class
        );
        http.addFilterAfter(
            new ActiveBearerUserFilter(usuarioRepository),
            BearerTokenAuthenticationFilter.class
        );
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
            SecretKey key = new SecretKeySpec(digest, "HmacSHA256");
            NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(key)
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256)
                .build();
            decoder.setJwtValidator(new org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(jwtProperties.getIssuer()),
                new JwtClaimValidator<List<String>>(
                    "aud",
                    aud -> aud != null && aud.contains(jwtProperties.getAudience())
                )
            ));
            return decoder;
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo inicializar el validador JWT", ex);
        }
    }

    private static void writeError(HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"status\":"
            + status.value()
            + ",\"message\":\""
            + message.replace("\"", "\\\"")
            + "\"}");
    }

    private static final class LegacySessionAuthenticationFilter extends OncePerRequestFilter {
        private final UsuarioRepository usuarioRepository;

        private LegacySessionAuthenticationFilter(UsuarioRepository usuarioRepository) {
            this.usuarioRepository = usuarioRepository;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request,
                                        HttpServletResponse response,
                                        FilterChain filterChain)
                throws ServletException, IOException {
            Authentication existing = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
            if (existing == null || !existing.isAuthenticated()) {
                var session = request.getSession(false);
                Object value = session == null ? null : session.getAttribute("usuarioLogueado");
                if (value instanceof UsuarioSession sessionUser) {
                    Usuario persisted = usuarioRepository.findById(sessionUser.getId()).orElse(null);
                    Object credentialVersion = session.getAttribute("credentialVersion");
                    boolean currentCredential = credentialVersion instanceof Number version
                            && persisted != null
                            && version.intValue() == persisted.getCredentialVersion();
                    boolean verifiedBuyer = !(persisted instanceof org.handel.incheki.model.Cliente cliente)
                            || cliente.isEmailVerificado();
                    if (persisted != null && persisted.isActivo() && currentCredential && verifiedBuyer) {
                        UsuarioSession principal = new UsuarioSession(
                            persisted.getId(),
                            persisted.getNombre(),
                            persisted.getApellido(),
                            persisted.getEmail(),
                            null,
                            persisted.getRol()
                        );
                        var authentication = new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + persisted.getRol().name()))
                        );
                        authentication.setDetails(principal);
                        org.springframework.security.core.context.SecurityContextHolder
                            .getContext().setAuthentication(authentication);
                    } else if (session != null) {
                        session.invalidate();
                    }
                }
            }
            filterChain.doFilter(request, response);
        }
    }

    private static final class ActiveBearerUserFilter extends OncePerRequestFilter {
        private final UsuarioRepository usuarioRepository;

        private ActiveBearerUserFilter(UsuarioRepository usuarioRepository) {
            this.usuarioRepository = usuarioRepository;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request,
                                        HttpServletResponse response,
                                        FilterChain filterChain)
                throws ServletException, IOException {
            Authentication authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
            if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
                Jwt jwt = jwtAuthentication.getToken();
                Long userId;
                try {
                    userId = Long.valueOf(jwt.getSubject());
                } catch (NumberFormatException ex) {
                    writeError(response, HttpStatus.UNAUTHORIZED, "Token inválido");
                    return;
                }
                Usuario persisted = usuarioRepository.findById(userId).orElse(null);
                if (persisted == null || !persisted.isActivo()) {
                    writeError(response, HttpStatus.UNAUTHORIZED, "Usuario inactivo");
                    return;
                }
                if (persisted instanceof org.handel.incheki.model.Cliente cliente
                        && !cliente.isEmailVerificado()) {
                    writeError(response, HttpStatus.UNAUTHORIZED, "El correo de la cuenta no está verificado");
                    return;
                }
                Object credentialVersionClaim = jwt.getClaim("credentialVersion");
                if (!(credentialVersionClaim instanceof Number credentialVersion)
                        || credentialVersion.intValue() != persisted.getCredentialVersion()) {
                    writeError(response, HttpStatus.UNAUTHORIZED, "Token revocado");
                    return;
                }
                Object sucursalClaim = jwt.getClaim("sucursalId");
                if (sucursalClaim != null) {
                    Long branchId;
                    try {
                        branchId = Long.valueOf(sucursalClaim.toString());
                    } catch (NumberFormatException ex) {
                        writeError(response, HttpStatus.UNAUTHORIZED, "Token inválido");
                        return;
                    }
                    if (persisted.getSucursal() == null
                            || !branchId.equals(persisted.getSucursal().getId())) {
                        writeError(response, HttpStatus.FORBIDDEN, "Fuera del ámbito de sucursal");
                        return;
                    }
                }
                UsuarioSession principal = new UsuarioSession(
                    persisted.getId(),
                    persisted.getNombre(),
                    persisted.getApellido(),
                    persisted.getEmail(),
                    null,
                    persisted.getRol()
                );
                var authenticated = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + persisted.getRol().name()))
                );
                authenticated.setDetails(principal);
                org.springframework.security.core.context.SecurityContextHolder
                    .getContext().setAuthentication(authenticated);
            }
            filterChain.doFilter(request, response);
        }
    }
}
