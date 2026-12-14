package org.handel.incheki.service;

import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.model.Administrador;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.service.impl.JwtTokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenServiceTest {

    @Test
    void generaUnAccessTokenConIssuerAudienceRolYSujeto() throws Exception {
        JwtProperties properties = new JwtProperties();
        properties.setIssuer("http://localhost:8080");
        properties.setAudience("incheky-api");
        properties.setSecret("test-only-secret-with-at-least-32-bytes");
        properties.setAccessTokenMinutes(10);

        Administrador usuario = Administrador.builder()
                .id(7L)
                .nombre("Ana")
                .apellido("Admin")
                .email("ana@example.com")
                .rol(Rol.ADMINISTRADOR)
                .activo(true)
                .credentialVersion(5)
                .numeroAdministrador(1L)
                .build();

        JwtTokenServiceImpl service = new JwtTokenServiceImpl(properties);
        String token = service.issueAccessToken(usuario);

        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(properties.getSecret().getBytes(StandardCharsets.UTF_8));
        SecretKey key = new SecretKeySpec(digest, "HmacSHA256");
        var decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        var jwt = decoder.decode(token);

        assertEquals("7", jwt.getSubject());
        assertEquals("http://localhost:8080", jwt.getIssuer().toString());
        assertEquals("ADMINISTRADOR", jwt.getClaimAsString("role"));
        assertTrue(jwt.getClaim("credentialVersion") instanceof Number version
                && version.intValue() == 5);
        assertTrue(jwt.getExpiresAt().isAfter(Instant.now()));
        assertNotNull(jwt.getId());
    }
}
