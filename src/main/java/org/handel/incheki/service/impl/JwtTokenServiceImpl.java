package org.handel.incheki.service.impl;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.service.JwtTokenService;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtTokenServiceImpl implements JwtTokenService {

    private final JwtProperties properties;

    @Override
    public String issueAccessToken(Usuario usuario) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(properties.getAccessTokenMinutes(), ChronoUnit.MINUTES);

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(properties.getIssuer())
                .audience(List.of(properties.getAudience()))
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .notBefore(issuedAt)
                .id(UUID.randomUUID().toString())
                .claim("role", usuario.getRol().name())
                .claim("active", usuario.isActivo())
                .claim("credentialVersion", usuario.getCredentialVersion());

        if (usuario.getSucursal() != null) {
            claims.claim("sucursalId", usuario.getSucursal().getId());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return encoder().encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    @Override
    public UsuarioSession issueSession(Usuario usuario) {
        String accessToken = issueAccessToken(usuario);
        return new UsuarioSession(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getEmail(),
                null,
                usuario.getRol(),
                accessToken,
                properties.getAccessTokenMinutes() * 60
        );
    }

    private JwtEncoder encoder() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(properties.getSecret().getBytes(StandardCharsets.UTF_8));
            SecretKey key = new SecretKeySpec(digest, "HmacSHA256");
            return new NimbusJwtEncoder(new ImmutableSecret<>(key));
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo inicializar el codificador JWT", ex);
        }
    }
}
